package com.huake.erp.wms.vo.req;

import lombok.Data;

@Data
public class WmsEntrySupplyInfoVo {
    private Long ibdId;
    private Long entryId;
    private String entryCode;
    private Integer entrySourceBillType;
    private Integer purchaseType;
    private Long entrySourceId;
    private String entrySourceCode;
    private String entrySourceCreator;

    public String getKeyIbdEntry() {
        return "" + ibdId + entryId;
    }
}
