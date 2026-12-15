package com.huake.erp.file.util;


import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.lang.Tuple;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.contants.FileConstant;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.FileNameFormatUtil;
import com.huake.erp.file.config.FileConfig;
import com.huake.erp.model.base.msg.FileErrorCode;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.model.system.util.FileStorageNameUtil;
import lombok.extern.slf4j.Slf4j;

import javax.mail.util.ByteArrayDataSource;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 流文件上传工具类
 *
 * @author xiaokang
 * @since 2024-04-18
 */
@Slf4j
public final class InputStreamUploadUtils {


    /**
     * 根据文件路径上传
     *
     * @param existFileMd5CodeMap 疑似存在的文件
     * @param files               上传的文件
     * @param objType             业务类型
     * @return 文件名称
     */
    public static Map<Long, List<SysFile>> uploadByInputStream(Map<String, List<SysFile>> existFileMd5CodeMap, List<Tuple> files, Integer objType, Long tenantId, Long orgId) {
        if (FileConstant.FILE_MINIO.equalsIgnoreCase(FileConfig.FILE_TYPE)) {
            return doUploadMinio(existFileMd5CodeMap, files, objType, tenantId, orgId);
        } else if (FileConstant.FILE_OSS.equalsIgnoreCase(FileConfig.FILE_TYPE)) {
            return doUploadOss(existFileMd5CodeMap, files, objType, tenantId, orgId);
        }
        throw new ServiceException(FileErrorCode.FILE_TYPE_UNKNOWN);
    }


    /**
     * 本地服务器文件批量上传
     *
     * @param tuples  上传的文件
     * @param objType 业务类型
     * @return 返回上传成功的文件名|文件路径|文件
     */
    public static Map<Long, List<SysFile>> doUploadOss(Map<String, List<SysFile>> existFileMd5CodeMap, List<Tuple> tuples, Integer objType, Long tenantId, Long orgId) {
        // 拼接本地最终上传目录
        Map<Long, List<SysFile>> fileMap = new HashMap<>();
        String ossFinalPath = FileUploadUtils.getOssFinalPath(tenantId, orgId, objType);
        for (Tuple tuple : tuples) {
            SysFile sysFile = new SysFile();
            ByteArrayDataSource dataSource = tuple.get(0);
            Long mailId = tuple.get(1);
            String md5Hex = tuple.get(4);
            sysFile.setMd5Code(md5Hex);
            try (InputStream inputStream = dataSource.getInputStream()) {
                sysFile.setFileSize(FileUtil.readableFileSize(inputStream.available()));
                sysFile.setFileBytes(FileByteSizeConvert.parse(sysFile.getFileSize()));
            } catch (Exception ignore) {
                log.warn("doUploadOss ignore");
            }
            // 如果流大小为0 直接略过不上传
            if ("0".equals(sysFile.getFileSize())) {
                continue;
            }
            try (InputStream inputStream = dataSource.getInputStream()) {
                String fileRealName = FileNameFormatUtil.formatFileName(dataSource.getName());
                String fileExt = FileUtil.getSuffix(fileRealName);
                String fileName = sysFile.getMd5Code() + "." + fileExt;
                String fileFinalPath = ossFinalPath + fileName;
                sysFile.setFileRealName(fileRealName);
                sysFile.setFileExt(fileExt);

                List<SysFile> fileCodeList = existFileMd5CodeMap.getOrDefault(md5Hex, new ArrayList<>());
                for (SysFile file : fileCodeList) {
                    if (!FileStorageNameUtil.isAbnormal(file.getFileStoragePath()) && FileUploadUtils.fileExists(file)) {
                        sysFile.setFileId(file.getFileId());
                        sysFile.setFilePath(file.getFilePath());
                        sysFile.setFileStoragePath(file.getFileStoragePath());
                        sysFile.setIsExists(true);
                        break;
                    }
                }
                if (Boolean.FALSE.equals(sysFile.getIsExists())) {
                    sysFile.setFilePath(doUploadWithOSS(inputStream, fileFinalPath));
                    sysFile.setFileStoragePath(fileFinalPath);
                    if (CollUtil.isNotEmpty(fileCodeList)) {
                        // 文件记录存在但是文件不存在需要上传后修复路径
                        sysFile.setFileId(fileCodeList.get(0).getFileId());
                        sysFile.setNeedUpdatePath(true);
                    }
                }
                if (fileMap.containsKey(mailId)) {
                    List<SysFile> sysFiles = fileMap.get(mailId);
                    sysFiles.add(sysFile);
                    fileMap.put(mailId, sysFiles);
                } else {
                    fileMap.put(mailId, Lists.newArrayList(sysFile));
                }
            } catch (Exception e) {
                log.error("uploadByInputStream upload oss error", e);
                throw new ServiceException(FileErrorCode.STREAM_FILE_UPLOAD_FAILED);
            }
        }
        return fileMap;
    }


    /**
     * 本地服务器文件批量上传
     *
     * @param files   上传的文件
     * @param objType 业务类型
     * @return 返回上传成功的文件名|文件路径|文件
     */
    public static Map<Long, List<SysFile>> doUploadMinio(Map<String, List<SysFile>> existFileMd5CodeMap, List<Tuple> files, Integer objType, Long tenantId, Long orgId) {
        // 拼接本地最终上传目录
        Map<Long, List<SysFile>> fileMap = new HashMap<>();
        String prefixPath = FileConfig.MINIO_URL + StrPool.SLASH + FileConfig.MINIO_BUCKET_NAME + StrPool.SLASH;
        for (Tuple tuple : files) {
            ByteArrayDataSource dataSource = tuple.get(0);
            Long mailId = tuple.get(1);
            String md5Hex = tuple.get(4);
            SysFile sysFile = new SysFile();
            sysFile.setMd5Code(md5Hex);
            try (InputStream inputStream = dataSource.getInputStream()) {
                sysFile.setFileSize(FileUtil.readableFileSize(inputStream.available()));
                sysFile.setFileBytes(FileByteSizeConvert.parse(sysFile.getFileSize()));
            } catch (Exception ignore) {
                log.warn("doUploadMinio ignore");
            }

            String formatFileName = FileNameFormatUtil.formatFileName(dataSource.getName());
            sysFile.setFileRealName(formatFileName);
            String fileExt = FileUtil.getSuffix(formatFileName);
            String fileName = sysFile.getMd5Code() + "." + fileExt;

            String ossFinalPath = FileUploadUtils.getOssFinalPath(tenantId, orgId, objType);
            ossFinalPath = ossFinalPath + fileName;
            try (InputStream inputStream = dataSource.getInputStream()) {
                sysFile.setFileRealName(formatFileName);
                sysFile.setFileExt(FileUtil.getSuffix(formatFileName));

                List<SysFile> fileCodeList = existFileMd5CodeMap.getOrDefault(md5Hex, new ArrayList<>());
                for (SysFile file : fileCodeList) {
                    if (!FileStorageNameUtil.isAbnormal(file.getFileStoragePath()) && FileUploadUtils.fileExists(file)) {
                        sysFile.setFileId(file.getFileId());
                        sysFile.setFilePath(file.getFilePath());
                        sysFile.setFileStoragePath(file.getFileStoragePath());
                        sysFile.setIsExists(true);
                        break;
                    }
                }

                // 如果文件不存在才上传
                if (Boolean.FALSE.equals(sysFile.getIsExists())) {
                    doUploadWithMinio(inputStream, FileConfig.MINIO_BUCKET_NAME, ossFinalPath);
                    sysFile.setFileStoragePath(ossFinalPath);
                    sysFile.setFilePath(prefixPath + ossFinalPath);
                    if (CollUtil.isNotEmpty(fileCodeList)) {
                        // 文件记录存在但是文件不存在需要上传后修复路径
                        sysFile.setFileId(fileCodeList.get(0).getFileId());
                        sysFile.setNeedUpdatePath(true);
                    }
                }

                if (fileMap.containsKey(mailId)) {
                    List<SysFile> sysFiles = fileMap.get(mailId);
                    sysFiles.add(sysFile);
                    fileMap.put(mailId, sysFiles);
                } else {
                    fileMap.put(mailId, Lists.newArrayList(sysFile));
                }
            } catch (Exception e) {
                log.error("uploadByInputStream upload minio error", e);
                String msg = "The request signature we calculated does not match the signature you provided. Check your key and signing method.";
                if (CharSequenceUtil.isNotBlank(e.getMessage()) && e.getMessage().contains(msg)) {
                    throw new ServiceException(FileErrorCode.STREAM_FILE_UPLOAD_FAILED_2);
                }
                throw new ServiceException(FileErrorCode.STREAM_FILE_UPLOAD_FAILED);
            }
        }
        return fileMap;
    }


    private static void doUploadWithMinio(InputStream inputStream, String bucketName, String ossFinalPath) {
        try {
            MinIoUtil.uploadFile(inputStream, bucketName, ossFinalPath);
        } catch (Exception e) {
            log.error("minio upload failed ossFinalPath = {}", ossFinalPath, e);
        }
    }

    private static String doUploadWithOSS(InputStream inputStream, String fileFinalPath) {
        try {
            return OssUtil.doUpload(inputStream, fileFinalPath);
        } catch (Exception e) {
            log.error("oss upload failed ossFinalPath = {}", fileFinalPath, e);
        }
        return null;
    }


    private InputStreamUploadUtils() {
    }


}
