package com.huake.erp.business.service.print;

import com.huake.erp.common.tools.util.FileDownloadUtils;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.util.Objects;

@Service
@Slf4j
public class ExcelFileCheckService {

    @SneakyThrows
    public String checkFileAndPdfPageNumber(BizFileResp fileResp) {
        InputStream inputStream = FileDownloadUtils.downloadFile(fileResp);
        if (Objects.isNull(inputStream)) {
            //文件是否可以读取检查
            return fileResp.getFileRealName();
        }
        if (StringUtils.equalsAnyIgnoreCase("pdf", fileResp.getFileExt())) {
            //pdf页数检查
            PDDocument document = PDDocument.load(inputStream);
            int pageCount = document.getNumberOfPages();
            //检查页数，超过10页做
            if (pageCount > CommonConstants.PDF_PAGE_COUNT_MAX) {
                return fileResp.getFileRealName() + "[pdf页数超过阈值" + CommonConstants.PDF_PAGE_COUNT_MAX + "]";
            }
        }
        return null;
    }

}
