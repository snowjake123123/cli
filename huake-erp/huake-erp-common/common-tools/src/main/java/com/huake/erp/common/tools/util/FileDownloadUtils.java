package com.huake.erp.common.tools.util;

import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.extra.servlet.ServletUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.tools.contants.FileConstant;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.FileErrorCode;
import com.huake.erp.model.base.vo.FileDownLoadVo;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.model.system.entity.SysFileRelated;
import io.netty.util.CharsetUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.IOUtils;
import org.springframework.http.MediaType;

import javax.servlet.http.HttpServletResponse;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * @author xiaokang
 * @since 2023-03-08
 */
@Slf4j
public final class FileDownloadUtils {

    private FileDownloadUtils() {
    }

    /**
     * 文件下载
     *
     * @param response 响应response
     * @param fileVo   文件存储路径
     */
    public static void downloadFile(HttpServletResponse response, FileDownLoadVo fileVo) {
        if (FileConstant.FILE_OSS.equalsIgnoreCase(fileVo.getFileSourceType())
                || FileConstant.FILE_MINIO.equalsIgnoreCase(fileVo.getFileSourceType())) {
            remoteFileDownload(response, fileVo);
        }
    }

    /**
     * 文件下载
     *
     * @param sysFile 文件存储路径
     */
    public static InputStream downloadFile(SysFile sysFile) {
        if (FileConstant.FILE_OSS.equalsIgnoreCase(sysFile.getFileSourceType())
                || FileConstant.FILE_MINIO.equalsIgnoreCase(sysFile.getFileSourceType())) {
            return remoteFileDownload(sysFile.getFilePath());
        }
        return null;
    }


    /**
     * 下载原始文件地址，沿用旧入口的文件名编码规则。
     *
     * @param filePath 尚未编码的文件地址
     * @return 文件输入流，由调用方关闭
     */
    public static InputStream downloadFile(String filePath) {
        return remoteFileDownload(FileUrlHandleUtil.handlerUrl(filePath));
    }

    /**
     * 文件下载
     *
     * @param sysFileRelated 文件存储路径
     */
    public static InputStream downloadFile(SysFileRelated sysFileRelated) {
        if (FileConstant.FILE_OSS.equalsIgnoreCase(sysFileRelated.getFileSourceType())
                || FileConstant.FILE_MINIO.equalsIgnoreCase(sysFileRelated.getFileSourceType())) {
            InputStream inputStream = null;
            try {
                inputStream = new URL(FileUrlHandleUtil.handlerUrl(sysFileRelated.getFilePath())).openStream();
            } catch (IOException e) {
                log.error("remoteFileDownload IOException ", e);
            }
            return inputStream;
        }
        return null;
    }

    /**
     * 远程文件下载
     *
     * @param response       响应流
     * @param fileDownLoadVo 文件
     */
    private static void remoteFileDownload(HttpServletResponse response, FileDownLoadVo fileDownLoadVo) {
        String fileName = URLEncoder.encode(fileDownLoadVo.getFileRealName(), CharsetUtil.UTF_8);
        // 下载参数由 SysFile 转换，访问地址已完成编码。
        String filePath = fileDownLoadVo.getFilePath();

        // 使用缓冲流，提高效率
        response.addHeader("content-disposition",
                "attachment;filename=" + URLEncoder.encode(fileName, StandardCharsets.UTF_8));
        response.addHeader("content-type", MediaType.APPLICATION_OCTET_STREAM_VALUE);
        response.setCharacterEncoding("utf-8");
        try (BufferedInputStream fis = new BufferedInputStream(
                new URL(filePath).openStream())) {
            // .创建响应输出流，ServletOutputStream继承与OutputStream，属于节点流
            OutputStream sos = response.getOutputStream();
            try (BufferedOutputStream bos = new BufferedOutputStream(sos)) {
                // 读取文件，写出文件到浏览器，即下载
                byte[] buffer = new byte[FileConstant.DOWNLOAD_BYTE_SIZE_2048];
                int len;
                while ((len = fis.read(buffer)) != -1) {
                    bos.write(buffer, 0, len);
                }
                sos.flush();
            } catch (Exception e) {
                log.error("remoteFileDownload bos IOException ", e);
            }
        } catch (IOException e) {
            log.error("remoteFileDownload IOException ", e);
            if (e instanceof FileNotFoundException) {
                throw new ServiceException(FileErrorCode.FILE_ERROR);
            }
        }
    }

    /**
     * 读取已编码的远程文件访问地址，避免重复编码。
     *
     * @param filePath 已编码的文件访问地址
     * @return 文件输入流，由调用方关闭
     */
    private static InputStream remoteFileDownload(String filePath) {
        try {
            return new URL(filePath).openStream();
        } catch (IOException e) {
            log.error("remoteFileDownload IOException ", e);
            throw new ServiceException(FileErrorCode.FILE_DOWNLOAD_ERROR);
        }
    }

    /**
     * 文件打成压缩包下载
     *
     * @param response    响应流
     * @param sysFileList 下载文件
     */
    public static void downloadZipFile(HttpServletResponse response, List<SysFile> sysFileList, String downloadName) {
        BufferedInputStream fis = null;
        try (ZipOutputStream zos = new ZipOutputStream(response.getOutputStream())) {
            // 文件的名称
            String downloadFilename = IdWorker.getIdStr() + ".zip";
            if (CharSequenceUtil.isNotBlank(downloadName)) {
                downloadFilename = downloadName;
            }
            // 转换中文否则可能会产生乱码
            downloadFilename = URLEncoder.encode(downloadFilename, CharsetUtil.UTF_8);
            // 指明response的返回对象是文件流
            response.setContentType("application/octet-stream");
            // 设置在下载框默认显示的文件名
            response.setHeader("Content-Disposition", "attachment;filename=" + downloadFilename);

            // 将文件打成压缩包并下载
            for (SysFile sysFile : sysFileList) {
                String url = sysFile.getFilePath();
                zos.putNextEntry(new ZipEntry(sysFile.getFileRealName()));
                // 读取远程文件
                if (FileConstant.FILE_OSS.equalsIgnoreCase(sysFile.getFileSourceType())
                        || FileConstant.FILE_MINIO.equalsIgnoreCase(sysFile.getFileSourceType())) {
                    HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
                    conn.setReadTimeout(FileConstant.HTTP_READ_TIMEOUT);
                    conn.setConnectTimeout(FileConstant.HTTP_READ_TIMEOUT);
                    conn.setRequestMethod(ServletUtil.METHOD_GET);
                    if (conn.getResponseCode() == HttpURLConnection.HTTP_OK) {
                        fis = new BufferedInputStream(conn.getInputStream());
                    }
                } else {
                    File file = new File(sysFile.getFilePath());
                    fis = new BufferedInputStream(new FileInputStream(file));
                }
                byte[] buffer = new byte[FileConstant.DOWNLOAD_BYTE_SIZE_2048];
                int read;
                if (null != fis) {
                    while ((read = fis.read(buffer)) != -1) {
                        zos.write(buffer, 0, read);
                    }
                    fis.close();
                }
            }
        } catch (Exception e) {
            log.error("下载文件失败", e);
        } finally {
            IOUtils.closeQuietly(fis);
        }
    }


}
