package com.huake.erp.file.api.dto;

import com.huake.erp.model.system.vo.req.BizFileReq;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class BizFileReqsAndObjIdDto implements Serializable {
    List<BizFileReq> fileReqList;
    private Long objId;
}
