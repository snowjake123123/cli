package com.huake.erp.edm.clue.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.edm.clue.dao.BoClueContactTypeValueMapper;
import com.huake.erp.bo.dto.BoClueContactTypeValueDto;
import com.huake.erp.bo.entity.BoClueContactTypeValue;
import com.huake.erp.bo.vo.BoClueContactTypeValueVo;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @Author: rex
 * @Description: 联系人联系方式字段值关联表 impl
 * @Date: 2025-03-06
 */
@Service("boClueContactTypeValueService")
public class BoClueContactTypeValueService extends ServiceImpl<BoClueContactTypeValueMapper, BoClueContactTypeValue> {

    public Object list(BoClueContactTypeValueDto condition) {
        LambdaQueryWrapper<BoClueContactTypeValue> wrapper = new LambdaQueryWrapper<>();
        return baseMapper.selectPage(new Page<>(condition.getPageNum(), condition.getPageSize()), wrapper);
    }

    public void save(BoClueContactTypeValueDto dto) {
        this.save(dto.toEntity());
    }

    public void update(BoClueContactTypeValueDto dto) {
        this.updateById(dto.toEntity());
    }

    public BoClueContactTypeValueVo info(long id) {
        return BoClueContactTypeValueVo.fromEntity(this.getById(id));
    }

    public void delete(List<Long> ids) {
        this.removeByIds(ids);
    }

    /**
     * 获取 联系方式
     *
     * @param clueIds 线索id
     * @return
     */
    public List<BoClueContactTypeValueVo> getlist(List<Long> clueIds) {
        LambdaQueryWrapper<BoClueContactTypeValue> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(BoClueContactTypeValue::getClueId, clueIds);
        return BeanUtil.copyToList(baseMapper.selectList(wrapper), BoClueContactTypeValueVo.class);
    }

    public static Map<String, BoClueContactTypeValueVo> getContactTypeCodeMap(List<BoClueContactTypeValueVo> typeValueList) {
        Map<String, BoClueContactTypeValueVo> boClueBaseMap = new HashMap<>();
        if (CollectionUtils.isNotEmpty(typeValueList)) {
            boClueBaseMap = typeValueList.stream().collect(Collectors.toMap(BoClueContactTypeValueVo::getContactTypeCode, Function.identity()));
        }
        return boClueBaseMap;
    }

    /**
     * 保存更新 联系方式
     *
     * @param clueId
     * @return
     */
    public void saveOrUpdateContact(Long clueId, List<BoClueContactTypeValue> contactTypeList, SecurityUserInfo user) {
        baseMapper.deleteByClueIds(Lists.newArrayList(clueId));
        if (ObjectUtil.isNull(clueId) || ObjectUtil.isEmpty(contactTypeList)) {
            return;
        }
        Date now = new Date();
        contactTypeList.forEach(obj -> {
            obj.setId(IdWorker.getId());
            obj.setClueId(clueId);
            obj.setCreateBy(user.getUserId());
            obj.setUpdateBy(user.getUserId());
            obj.setCreateTime(now);
            obj.setUpdateTime(now);
            obj.setOrgId(user.getOrgId());
            obj.setTenantId(user.getTenantId());
        });
        baseMapper.insertBatch(contactTypeList);
    }
}
