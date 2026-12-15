package com.huake.erp.crm.service.app;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.crm.dao.app.CrmConflictAppMapper;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.enums.CustomerStatusEnum;
import com.huake.erp.crm.service.CrmConflictService;
import com.huake.erp.crm.vo.req.CrmCustomerConflictReqVo;
import com.huake.erp.crm.vo.req.app.CrmConflictPageAppReqVo;
import com.huake.erp.crm.vo.resp.CrmCustomerConflictPageVo;
import com.huake.erp.crm.vo.resp.app.CrmConflictPageAppRespVo;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 移动端冲突查询服务类
 *
 * @author heyangyang
 * @since 2024-02-01
 */

@Service
public class CrmConflictAppService extends ServiceImpl<CrmConflictAppMapper, CrmCustomerBase> {

    @Resource
    private CrmConflictService crmConflictService;

    /**
     * 移动端冲突查询分页查询
     *
     * @param appReqVo 查询条件
     * @return 返回结果
     */
    public BaseResult<Page<CrmConflictPageAppRespVo>> page(CrmConflictPageAppReqVo appReqVo) {
        Page<CrmConflictPageAppRespVo> result = new Page<>(appReqVo.getPageNum(), appReqVo.getPageSize());
        CrmCustomerConflictReqVo reqVo = new CrmCustomerConflictReqVo();
        reqVo.setPageNum(appReqVo.getPageNum());
        reqVo.setPageSize(appReqVo.getPageSize());
        reqVo.setSearchListKey(appReqVo.getKeyword());
        Page<CrmCustomerConflictPageVo> conflictPage = crmConflictService.doConflictPage(reqVo, Arrays.asList(CustomerStatusEnum.NORMAL.getValue(), CustomerStatusEnum.PUBLIC.getValue()));
        List<CrmCustomerConflictPageVo> records = conflictPage.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            List<CrmConflictPageAppRespVo> convertedRecords = records.stream()
                    .map(record -> {
                        CrmConflictPageAppRespVo conflictPageAppRespVo = new CrmConflictPageAppRespVo();
                        BeanUtils.copyProperties(record, conflictPageAppRespVo);
                        conflictPageAppRespVo.setReleaseDate(record.getReleaseTime());
                        return conflictPageAppRespVo;
                    })
                    .collect(Collectors.toList());
            // 复制分页信息
            result.setRecords(convertedRecords);
            result.setCurrent(conflictPage.getCurrent());
            result.setSize(conflictPage.getSize());
            result.setTotal(conflictPage.getTotal());
        }
        return BaseResult.ofSuccess(result);
    }

}