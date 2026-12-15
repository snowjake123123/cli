package com.huake.erp.business.service.print;

import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.entity.SysRuleBill;
import com.huake.erp.user.service.IBizPrintService;

import java.io.OutputStream;
import java.util.Map;

public class PrintHandlerParams {
    SysFileRelated fileRelated;
    SysRuleBill bill;
    Long orderId;
    OutputStream out;
    IBizPrintService bizPrintService;
    Long collectionAccountId;
    Integer attachmentType;
    Map<String, String> electronicSignaturePathMap;
    boolean isPdf;

    public PrintHandlerParams(SysFileRelated fileRelated, SysRuleBill bill, Long orderId, OutputStream out,
                              IBizPrintService bizPrintService, Long collectionAccountId, Integer attachmentType,
                              Map<String, String> electronicSignaturePathMap, boolean isPdf) {
        this.fileRelated = fileRelated;
        this.bill = bill;
        this.orderId = orderId;
        this.out = out;
        this.bizPrintService = bizPrintService;
        this.collectionAccountId = collectionAccountId;
        this.attachmentType = attachmentType;
        this.electronicSignaturePathMap = electronicSignaturePathMap;
        this.isPdf = isPdf;
    }
}
