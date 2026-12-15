package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.wms.entity.WmsTransferOutProductDetail;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 库存调拨出库单产品仓位数量详情表(WmsTransferOutProductDetail)表数据库访问层
 *
 * @author sunxk
 * @since 2023-05-24
 */
@Mapper
public interface WmsTransferOutProductDetailMapper extends BaseMapper<WmsTransferOutProductDetail> {

    /**
     * 通过ID查询单条数据
     *
     * @param id 主键
     * @return 实例对象
     */
    WmsTransferOutProductDetail queryById(Long id);

    /**
     * 扫描全部批次号或批次类型缺失的明细行（跨租户组织，TX-100 迁移重建专用）。
     *
     * @return 缺失批次数据的明细行
     */
    @InterceptorIgnore(tenantLine = "true")
    List<WmsTransferOutProductDetail> selectEmptyBatchRows();

    /**
     * 批量重建写入：按主键全量插入重建行（跨租户组织，tenant_id 以行数据为准，TX-100 专用）。
     *
     * @param rows 重建行
     * @return 写入行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int insertRebuildRows(@Param("rows") List<WmsTransferOutProductDetail> rows);

    /**
     * 批量重建更新：按主键更新仓库、仓位、批次号、批次类型、外部批次号与数量
     * （跨租户组织，TX-100 专用）。
     *
     * @param rows 重建行
     * @return 更新行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int updateRebuildRows(@Param("rows") List<WmsTransferOutProductDetail> rows);

    /**
     * 物理删除调拨出库明细重建克隆行（迁移废弃专用，见 TX-047）：
     * 同 line_key 仅保留最小 ID 的原行，克隆行只由重建接口写入、不被历史单据引用。
     *
     * @return 删除行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int physicalDeleteClonedRowsIgnoreTenant();

    /**
     * 清空调拨出库明细行的批次号字段（迁移废弃专用，见 TX-047）：
     * 重建写入的批次号为迁移生成的 WMS 批次身份，迁移废弃后失效，
     * 置空后还原到重建接口可重新处理的空批次状态。
     *
     * @return 更新行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int clearBatchFieldsIgnoreTenant();
}
