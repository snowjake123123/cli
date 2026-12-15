package com.huake.erp.file.vo.resp;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class FileObjIdObjTypeVo {

    /**
     * 业务关联id
     */
    private Long relatedId;

    /**
     * 使用对象类型 枚举维护
     */
    private Integer objType;

    /**
     * 使用对象id
     */
    private Long objId;

}
