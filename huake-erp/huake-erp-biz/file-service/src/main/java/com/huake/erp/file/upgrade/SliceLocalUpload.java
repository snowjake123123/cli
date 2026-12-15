package com.huake.erp.file.upgrade;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.text.StrPool;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.file.vo.UploadFileParam;
import com.huake.erp.model.base.msg.FileErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysFile;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FileUtils;
import org.springframework.http.HttpStatus;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.StandardCopyOption;


/**
 * @author xiaokang
 * @since 2023-03-03
 */
@Slf4j
public final class SliceLocalUpload {

    private SliceLocalUpload() {
    }


    /**
     * 文件分片、断点续传上传程序
     * 创建 文件名.conf 文件记录已上传分片信息
     * 使用 RandomAccessFile(随机访问文件) 类随机指定位置写入文件,类似于合成分片
     * 检验分片文件是否全部上传完成，重命名缓存文件
     * chunkSize    每块分片的大小,单位:字节(这个值需要与前端JS的值保持一致) 5M=5242880
     *
     * @param param         上传文件时 需要接收的基本参数信息
     * @param confFilePath  分片配置文件的路径,考虑到配置文件与缓存文件分开的情况(不包含文件名)
     * @param uploadDirPath 上传文件的路径,同时也是生成缓存文件的路径(不包含文件名)
     * @return 返回文件上传状态
     * 200:文件上传成功、单个分片文件上传成功、未全部上传成功
     * 201:文件全部上传完成、所有分片全部上传完成、文件完成合并后重命名操作(同时返回 {@link SysFile} 信息)
     * 500:文件上传失败、文件上传异常
     */
    public static synchronized BaseResult<SysFile> sliceUploader(
            UploadFileParam param, String confFilePath, String uploadDirPath) {

        long chunkSize = param.getChunkSize();
        int chunk = param.getChunk();
        String paramName = param.getName();
        MultipartFile file = param.getFile();
        File confFile = FileUtil.file(FileUtil.mkdir(confFilePath), String.format("%s.conf", paramName));
        RandomAccessFile accessTmpFile = null;
        File tmpFile = null;
        try (RandomAccessFile accessConfFile = new RandomAccessFile(confFile, "rw")) {
            // 分片配置文件
            // 把该分段标记为 true 表示完成
            accessConfFile.setLength(param.getChunks());
            accessConfFile.seek(chunk);
            accessConfFile.write(Byte.MAX_VALUE);
            // _tmp的缓存文件对象
            tmpFile = FileUtil.file(FileUtil.mkdir(uploadDirPath), String.format("%s_tmp", paramName));
            // 随机位置写入文件
            accessTmpFile = new RandomAccessFile(tmpFile, "rw");
            long offset = chunkSize * chunk;
            // 定位到该分片的偏移量、写入该分片数据、释放
            accessTmpFile.seek(offset);
            accessTmpFile.write(file.getBytes());
            // 检查是否全部分片都成功上传
            byte[] completeList = FileUtils.readFileToByteArray(confFile);
            byte isComplete = Byte.MAX_VALUE;
            for (int i = 0; i < completeList.length && isComplete == Byte.MAX_VALUE; i++) {
                // 与运算, 如果有部分没有完成则 isComplete 不是 Byte.MAX_VALUE
                isComplete = (byte) (isComplete & completeList[i]);
            }

            if (isComplete == Byte.MAX_VALUE) {
                // 全部分片上传完成
                return getSysFileBaseResult(param, paramName, file, tmpFile);
            }
            return BaseResult.ofSuccess();
        } catch (IOException e) {
            log.error("sliceUploader exception", e);
            return BaseResult.ofFail(FileErrorCode.FILE_UPLOAD_FAILED);
        } finally {
            if (null != accessTmpFile) {
                try {
                    accessTmpFile.close();
                } catch (IOException e) {
                    log.error("accessTmpFile close exception", e);
                }
            }
            if (null != tmpFile) {
                FileUtil.del(tmpFile);
            }
        }
    }

    private static BaseResult<SysFile> getSysFileBaseResult(
            UploadFileParam param, String paramName, MultipartFile file, File tmpFile) {
        String suffix = FileUtil.getSuffix(file.getOriginalFilename());
        String newName = IdWorker.getId() + StrPool.DOT + suffix;
        boolean isSuccess = false;
        try {
            isSuccess = renameFile(tmpFile, newName);
        } catch (IOException e) {
            log.error("renameFile file error ", e);
        }

        if (!isSuccess) {
            log.error("renameFile file error ");
            return BaseResult.ofFail(FileErrorCode.FILE_FAILED_TO_BE_RENAMED);
        }
        // 全部上传成功后构建文件对象
        SysFile sysFile = new SysFile();
        sysFile.setFileId(IdWorker.getId());
        sysFile.setFilePath(tmpFile.getParent() + newName);
//        sysFile.setObjType(param.getObjType());
//        sysFile.setObjId(param.getObjId());
        sysFile.setFileRealName(paramName);
        sysFile.setFileExt(suffix);
        sysFile.setFileSize(FileUtil.readableFileSize(file.getSize()));
        // 设置文件MD5值
        sysFile.setMd5Code(param.getMd5());
        return BaseResult.ofSuccess(HttpStatus.CREATED.value(), "文件上传完成", sysFile);
    }


    /**
     * 用于上传成功后重命名文件
     *
     * @param toBeRenamed   需要重命名的文件对象
     * @param toFileNewName 文件新的名字
     * @return 返回重命名是否成功
     */
    private static boolean renameFile(File toBeRenamed, String toFileNewName) throws IOException {
        // 检查要重命名的文件是否存在，是否是文件
        if (!toBeRenamed.exists() || toBeRenamed.isDirectory()) {
            return false;
        }
        File newFile = new File(toBeRenamed.getParent() + File.separatorChar + toFileNewName);
        boolean isCreateSuccess = false;
        if (!newFile.exists()) {
            isCreateSuccess = newFile.createNewFile();
        }
        if (isCreateSuccess) {
            FileUtil.copyFile(toBeRenamed, newFile, StandardCopyOption.REPLACE_EXISTING);
        }
        return isCreateSuccess;
    }

}
