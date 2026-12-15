package com.huake.erp.file.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ObjIdsAndObjTypeDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 4244807860166645583L;
    
    private List<Long> objIds;
    private Integer objType;
}
