package com.huake.erp.wms.vo.resp;

import lombok.Data;

@Data
public class WmsIbdBaseVo {
    private Long entryId;
    private String billCode;
    private Long preparedBy;
    private Integer entryType;
    private String remarks;
    private Long warehouseId;
    private Integer billType;
    private Boolean isFactoryDirect = false;

    public WmsIbdBaseVo withEntryId(Long entryId) {
        this.entryId = entryId;
        return this;
    }

    public WmsIbdBaseVo withBillCode(String entryCode) {
        this.billCode = entryCode;
        return this;
    }

    public WmsIbdBaseVo withPreparedBy(Long entryPreparedBy) {
        this.preparedBy = entryPreparedBy;
        return this;
    }

    public WmsIbdBaseVo withRemarks(String remarks) {
        this.remarks = remarks;
        return this;
    }

    public WmsIbdBaseVo withEntryType(Integer entryType) {
        this.entryType = entryType;
        return this;
    }

    public WmsIbdBaseVo withWarehouseId(Long warehouseId) {
        this.warehouseId = warehouseId;
        return this;
    }

    public WmsIbdBaseVo withBillType(Integer billType) {
        this.billType = billType;
        return this;
    }

    public WmsIbdBaseVo withIsFactoryDirect(Boolean isFactoryDirect) {
        this.isFactoryDirect = isFactoryDirect;
        return this;
    }
}
