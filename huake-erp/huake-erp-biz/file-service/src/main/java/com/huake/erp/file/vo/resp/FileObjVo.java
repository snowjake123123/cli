package com.huake.erp.file.vo.resp;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;


/**
 * @author xiaokang
 * @since 2024-06-27
 */
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class FileObjVo {

    private Long fileId;

    private List<FileObjIdObjTypeVo> objVos = new ArrayList<>();

}
