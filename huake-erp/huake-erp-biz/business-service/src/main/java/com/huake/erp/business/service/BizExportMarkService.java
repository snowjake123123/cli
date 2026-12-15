package com.huake.erp.business.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.dao.BizExportMarkMapper;
import com.huake.erp.business.entity.BizExportMark;
import com.huake.erp.business.vo.resp.BizExportMarkVo;
import com.huake.erp.file.service.SysFileService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;

/**
 * 出口订单物流信息 服务实现类
 *
 * @author heyangyang
 * @since 2023-03-03
 */
@Service
@Slf4j
public class BizExportMarkService extends ServiceImpl<BizExportMarkMapper, BizExportMark> {

    @Resource
    private SysFileService sysFileService;

    /**
     * 物流信息保存
     *
     * @param exportOrdId          订单id
     * @param logisticsInformation 物流信息
     */
    public void insert(Long exportOrdId,
                       BizExportMark logisticsInformation) {
        if (Objects.isNull(logisticsInformation)) {
            return;
        }
        LambdaQueryWrapper<BizExportMark> eq = new LambdaQueryWrapper<BizExportMark>()
                .eq(BizExportMark::getExportOdId, exportOrdId);
        if (CollUtil.isNotEmpty(list(eq))) {
            remove(eq);
        }
        logisticsInformation.setExportOdId(exportOrdId);
        save(logisticsInformation);
    }

    /**
     * 根据出口订单获取物流信息
     *
     * @param exportOrdId 出口订单
     * @return 物流信息
     */
    public BizExportMarkVo getLogisticsInformationByExportOrdId(Long exportOrdId) {
        LambdaQueryWrapper<BizExportMark> queryWrapper =
                new LambdaQueryWrapper<BizExportMark>()
                        .eq(BizExportMark::getExportOdId, exportOrdId);
        BizExportMark information = getOne(queryWrapper);
        BizExportMarkVo informationVo = new BizExportMarkVo();
        if (Objects.isNull(information)) {
            return informationVo;
        }
        BeanUtil.copyProperties(information, informationVo);

        return informationVo;
    }

    /**
     * 根据出口订单集合获取物流信息
     *
     * @param exportOdIdList 出口订单id集合
     * @return 出口订单物流信息
     */
    public List<BizExportMark> getLogisticsInformationByExportOrdIdList(List<Long> exportOdIdList) {
        if (CollUtil.isEmpty(exportOdIdList)) {
            return Lists.newArrayList();
        }
        LambdaQueryWrapper<BizExportMark> queryWrapper =
                new LambdaQueryWrapper<BizExportMark>()
                        .in(BizExportMark::getExportOdId, exportOdIdList);
        return list(queryWrapper);
    }

    /**
     * 编辑物流信息
     *
     * @param exportOrdId          订单id
     * @param logisticsInformation 物流信息
     */
    public void edit(Long exportOrdId, BizExportMark logisticsInformation) {
        BizExportMarkVo logisticsInformationVo =
                getLogisticsInformationByExportOrdId(exportOrdId);
        if (Objects.isNull(logisticsInformation)) {
            if (Objects.isNull(logisticsInformationVo)) {
                return;
            }

            removeById(logisticsInformationVo.getId());
            return;
        }

        if (Objects.isNull(logisticsInformation.getId())) {
            // 新增
            insert(exportOrdId, logisticsInformation);
        } else {
            // 修改
            updateById(logisticsInformation);
        }
    }

    /**
     * 批量删除文件信息
     *
     * @param exportOrdIds 订单集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteFiles(List<Long> exportOrdIds) {
        sysFileService.deleteFileByObjIds(exportOrdIds);

        LambdaQueryWrapper<BizExportMark> queryWrapper =
                new LambdaQueryWrapper<BizExportMark>()
                        .in(BizExportMark::getExportOdId, exportOrdIds);
        List<BizExportMark> list = list(queryWrapper);
        if (CollUtil.isNotEmpty(list)) {
            List<Long> removeIds = list.stream().map(BizExportMark::getId).toList();
            removeBatchByIds(removeIds);
        }
    }
}
