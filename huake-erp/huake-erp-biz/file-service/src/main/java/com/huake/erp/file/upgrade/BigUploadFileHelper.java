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
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.StandardCopyOption;

/**
 * 大文件分片上传实现类
 *
 * @author xiaokang
 * @since 2023-03-09
 */
@Service
@Slf4j
public class BigUploadFileHelper {

    /**
     * 分片上传
     *
     * @param param         上传文件信息
     * @param uploadDirPath 上传目录
     * @return #{@link SysFile}
     */
    public synchronized BaseResult<SysFile> uploadFile(UploadFileParam param, String uploadDirPath) throws IOException {
        String fileName = param.getName();
        String tempFileName = fileName + "_tmp";
        File tmpDir = new File(uploadDirPath);
        File tmpFile = new File(uploadDirPath, tempFileName);
        if (!tmpDir.exists()) {
            boolean isCreate = tmpDir.mkdirs();
            if (!isCreate) {
                return BaseResult.ofFail(FileErrorCode.DIRECTORY_CREATION_FAILED);
            }
        }
        boolean isOk;
        Long fileId = null;
        try (RandomAccessFile accessTmpFile = new RandomAccessFile(tmpFile, "rw")) {
            //写入该分片数据
            long offset = param.getChunkSize() * param.getChunk();
            // 定位到该分片的偏移量、写入该分片数据、释放
            accessTmpFile.seek(offset);
            accessTmpFile.write(param.getFile().getBytes());
            isOk = checkUploadProgress(param, uploadDirPath);
            if (isOk) {
                fileId = IdWorker.getId();
                String suffix = FileUtil.getSuffix(param.getFile().getOriginalFilename());
                String newName = fileId + StrPool.DOT + suffix;
                boolean flag = renameFile(tmpFile, newName, uploadDirPath);
                log.info("upload complete !!" + flag + " name=" + fileName);
            }
        }
        // 上传完成后
        if (isOk) {
            FileUtil.del(tmpFile);
            return buildSysFileResult(param, fileId, fileName, param.getFile(), tmpFile);
        }
        return BaseResult.ofSuccess();
    }

    private static BaseResult<SysFile> buildSysFileResult(UploadFileParam param, Long fileId,
                                                          String fileName, MultipartFile file, File tmpFile) {
        String suffix = FileUtil.getSuffix(file.getOriginalFilename());
        String newName = fileId + StrPool.DOT + suffix;
        // 全部上传成功后构建文件对象
        SysFile sysFile = new SysFile();
        sysFile.setFileId(fileId);
        String path = tmpFile.getParent() + File.separatorChar + newName;
        path = path.replace("\\\\", "/").replace("\\", "/");
        sysFile.setFilePath(path);
        sysFile.setFileStoragePath(path);
//        sysFile.setObjType(param.getObjType());
//        sysFile.setObjId(param.getObjId());
        sysFile.setFileRealName(fileName);
        sysFile.setFileExt(suffix);
        sysFile.setFileSize(FileUtil.readableFileSize(param.getFileTotalSize()));
        // 设置文件MD5值
        sysFile.setMd5Code(param.getMd5());
        return BaseResult.ofSuccess(HttpStatus.CREATED.value(), "文件上传完成", sysFile);
    }


    private boolean checkUploadProgress(UploadFileParam param, String uploadDirPath) throws IOException {
        String fileName = param.getName();
        File confFile;
        synchronized (this) {
            confFile = new File(uploadDirPath, fileName + ".conf");
        }
        try (RandomAccessFile accessConfFile = new RandomAccessFile(confFile, "rw")) {
            //把该分段标记为 true 表示完成
            accessConfFile.setLength(param.getChunks());
            accessConfFile.seek(param.getChunk());
            accessConfFile.write(Byte.MAX_VALUE);
            //completeList 检查是否全部完成,如果数组里是否全部都是(全部分片都成功上传)
            byte[] completeList = FileUtils.readFileToByteArray(confFile);
            byte isComplete = Byte.MAX_VALUE;
            for (int i = 0; i < completeList.length && isComplete == Byte.MAX_VALUE; i++) {
                //与运算, 如果有部分没有完成则 isComplete 不是 Byte.MAX_VALUE
                isComplete = (byte) (isComplete & completeList[i]);
            }
            log.info("the File 【" + param.getName() + "】 sum slice " + param.getChunks()
                    + " upload part  " + param.getChunk() + " complete?:" + isComplete);
            return isComplete == Byte.MAX_VALUE;
        }
    }

    /**
     * 文件重命名
     *
     * @param toBeRenamed   将要修改名字的文件
     * @param toFileNewName 新的名字
     * @return 问价你重命名成功后返回true否则返回false
     */
    public boolean renameFile(File toBeRenamed, String toFileNewName, String fileUploadPath) throws IOException {
        //检查要重命名的文件是否存在，是否是文件
        if (!toBeRenamed.exists() || toBeRenamed.isDirectory()) {
            log.error("File does not exist: " + toBeRenamed.getName());
            return false;
        }

        File newFile = new File(fileUploadPath + File.separatorChar + toFileNewName);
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
