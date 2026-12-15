package com.huake.erp.model.system.vo.req;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.google.common.collect.Lists;
import com.huake.erp.model.base.enums.FileMainImgEnum;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 业务附件信息-批量保存入参
 *
 * @author wangkai
 * @since 2023-04-10
 */
@Data
@ApiModel(value = "业务附件信息-批量保存入参")
public class BizFileReq implements Serializable {

    @Serial
    private static final long serialVersionUID = -8694981697516220637L;

    /**
     * 删除的附件ID
     */
    @ApiModelProperty(value = "删除的附件relatedId 注意不是fileId")
    private List<Long> deleteIdList = Lists.newArrayList();

    @ApiModelProperty("使用对象类型")
    private Integer objType;

    @ApiModelProperty("使用对象id")
    private Long objId;

    @ApiModelProperty(value = "新增文件信息")
    @JsonProperty("fileList")
    private List<SysFileRelated> addFileList = Lists.newArrayList();

    @ApiModelProperty(value = "更新文件信息")
    private List<SysFileRelated> updateFileList = Lists.newArrayList();

    /**
     * 设置业务类型
     *
     * @param objType 使用对象
     * @return 当前对象
     */
    public BizFileReq withObjType(Integer objType) {
        this.objType = objType;
        return this;
    }

    /**
     * 设置业务单据ID
     *
     * @param objId 单据ID
     * @return 当前对象
     */
    public BizFileReq withObjId(Long objId) {
        this.objId = objId;
        return this;
    }

    /**
     * 设置要删除的附件relatedId 注意不是fileId
     *
     * @param deleteIdList 删除的附件relatedId
     * @return 当前对象
     */
    public BizFileReq withDeleteRelatedIdList(List<Long> deleteIdList) {
        this.deleteIdList = deleteIdList;
        return this;
    }

    /**
     * 新增的附件列表 +++慎用+++
     *
     * @param fileIdList 要新增/更新的附件ID
     * @return 当前对象
     */
    public BizFileReq withAddFileIdList(List<Long> fileIdList) {
        if (CollUtil.isEmpty(fileIdList)) {
            return this;
        }
        this.addFileList = fileIdList.stream().map(id -> new SysFileRelated().withFileId(id))
                .toList();
        return this;
    }


    /**
     * 文件关联关系拷贝
     * <p>
     * 同时回填外层 objType/objId，服务端会按外层字段回填实体，缺省会把实体已设置的值置空
     *
     * @param fileRespList 源关联关系
     * @param objType      新业务对象类型
     * @param objId        新业务ID
     * @param createBy     新业务创建人
     * @return #{@link BizFileReq}
     */
    public BizFileReq copyFileRelated(List<BizFileResp> fileRespList, Integer objType, Long objId, Long createBy) {
        Date currentDate = new Date();
        this.objType = objType;
        this.objId = objId;
        List<SysFileRelated> relatedList = new ArrayList<>();
        for (BizFileResp fileResp : fileRespList) {
            SysFileRelated fileRelated = BeanUtil.copyProperties(fileResp, SysFileRelated.class);
            fileRelated.setRelatedId(null);
            fileRelated.setObjType(objType);
            fileRelated.setObjId(objId);
            fileRelated.setCreateBy(createBy);
            fileRelated.setCreateTime(currentDate);
            // 查询端 IFNULL(is_main,1) 的展示默认值不应物化落库：仅保留真实主图标记(0=是主图)，非主图置空
            if (!FileMainImgEnum.IS_FILE_MAIN.getValue().equals(fileRelated.getIsMain())) {
                fileRelated.setIsMain(null);
            }
            relatedList.add(fileRelated);
        }
        this.addFileList = relatedList;
        return this;
    }

}
