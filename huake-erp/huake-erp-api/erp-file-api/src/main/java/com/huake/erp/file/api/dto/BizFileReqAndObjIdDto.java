package com.huake.erp.file.api.dto;

import com.huake.erp.model.system.vo.req.BizFileReq;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class BizFileReqAndObjIdDto implements Serializable {
    private BizFileReq fileReq;
    private Long objId;
}
