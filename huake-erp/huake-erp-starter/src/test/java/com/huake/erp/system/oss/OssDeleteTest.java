package com.huake.erp.system.oss;

import com.aliyun.oss.ClientException;
import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.aliyun.oss.OSSException;
import com.aliyun.oss.model.DeleteObjectsRequest;
import com.aliyun.oss.model.DeleteObjectsResult;
import com.aliyun.oss.model.ListObjectsRequest;
import com.aliyun.oss.model.OSSObjectSummary;
import com.aliyun.oss.model.ObjectListing;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;


/**
 * 测试类
 *
 * @author xiaokang
 * @since 2025-08-28
 */
@Slf4j
public class OssDeleteTest {

    private final String endpoint;
    private final String accessKeyId;
    private final String accessKeySecret;
    private final String bucketName;

    public OssDeleteTest(String endpoint, String accessKeyId, String accessKeySecret, String bucketName) {
        this.endpoint = endpoint;
        this.accessKeyId = accessKeyId;
        this.accessKeySecret = accessKeySecret;
        this.bucketName = bucketName;
    }

    /**
     * 删除指定前缀的所有文件（相当于清空目录）
     *
     * @param prefix 目录前缀（例如 "src/"，不要以 / 开头）
     */
    public void deleteByPrefix(String prefix) {
        OSS client = new OSSClientBuilder().build(endpoint, accessKeyId, accessKeySecret);
        try {
            String nextMarker = null;
            ObjectListing objectListing;
            do {
                ListObjectsRequest listObjectsRequest = new ListObjectsRequest(bucketName)
                        .withPrefix(prefix)
                        .withMarker(nextMarker)
                        .withMaxKeys(1000); // 每次最多列 1000

                objectListing = client.listObjects(listObjectsRequest);
                List<OSSObjectSummary> summaries = objectListing.getObjectSummaries();

                if (!summaries.isEmpty()) {
                    List<String> keys = new ArrayList<>();
                    for (OSSObjectSummary s : summaries) {
                        keys.add(s.getKey());
                        log.info("准备删除: {}", s.getKey());
                    }

                    // 按 1000 个分批删除
                    for (int i = 0; i < keys.size(); i += 1000) {
                        int end = Math.min(i + 1000, keys.size());
                        List<String> batch = keys.subList(i, end);

                        DeleteObjectsRequest deleteObjectsRequest = new DeleteObjectsRequest(bucketName).withKeys(batch);

                        DeleteObjectsResult result = client.deleteObjects(deleteObjectsRequest);
                        log.info("已删除 {} 个文件", result.getDeletedObjects().size());
                    }
                }
                nextMarker = objectListing.getNextMarker();
            } while (objectListing.isTruncated());

            log.info("前缀 [{}] 删除完成", prefix);

        } catch (OSSException oe) {
            log.error("OSS 服务端异常: {}, RequestId={}", oe.getErrorMessage(), oe.getRequestId(), oe);
            throw oe;
        } catch (ClientException ce) {
            log.error("OSS 客户端异常: {}", ce.getMessage(), ce);
            throw ce;
        } finally {
            client.shutdown();
        }
    }

    /**
     * 批量删除多个前缀
     */
    public void deleteByPrefixes(List<String> prefixes) {
        for (String prefix : prefixes) {
            deleteByPrefix(prefix);
        }
    }

    public static void main(String[] args) {
        String endPoint = "";
        String accessKeyId = "";
        String accessKeySecret = "";
        String bucketName = "";
        OssDeleteTest ossDeleteUtils = new OssDeleteTest(
                endPoint,
                accessKeyId,
                accessKeySecret,
                bucketName
        );

        // 删除单个目录
        ossDeleteUtils.deleteByPrefix("temp/");
    }

}
