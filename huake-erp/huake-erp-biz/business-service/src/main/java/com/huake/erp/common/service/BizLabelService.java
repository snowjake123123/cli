package com.huake.erp.common.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.enums.BizLabelTypeEnum;
import com.huake.erp.common.dao.BizLabelMapper;
import com.huake.erp.common.entity.BizLabel;
import com.huake.erp.common.entity.BizLabelRelation;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.vo.BizLabelAddVo;
import com.huake.erp.common.vo.BizLabelSearchVo;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.vo.resp.SysUserListVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

/**
 * 标签服务层
 *
 * @author kimi
 * @since 2025-10-28
 **/
@Service
@Slf4j
public class BizLabelService extends ServiceImpl<BizLabelMapper, BizLabel> {
    @Resource
    private BizLabelRelationService relationService;
    @Resource
    private SysUserQueryService userQueryService;

    /**
     * 批量设置标签
     *
     * @param records    产品关联类
     * @param objIdField 产品信息/单据id字段
     * @param labelField 标签字段
     * @param <T>        record
     */
    public <T> void setLabelByObjIds(List<T> records, Function<T, Long> objIdField, Integer objType, String labelField) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<Long> objIds = records.stream().map(objIdField).toList();
        Map<Long, List<BizLabelRelation>> relationMap = relationService.selectLabelByObjIds(objIds, objType);
        for (T t : records) {
            BeanUtil.setProperty(t, labelField, relationMap.getOrDefault(objIdField.apply(t), CollUtil.newArrayList()));
        }
    }

    public <T> void setLabelByObjId(T t, Long objId, Integer objType, String labelField) {
        Map<Long, List<BizLabelRelation>> relationMap = relationService.selectLabelByObjIds(CollUtil.toList(objId), objType);
        BeanUtil.setProperty(t, labelField, relationMap.getOrDefault(objId, CollUtil.newArrayList()));
    }

    /**
     * 查询标签详情
     *
     * @param id 主键
     * @return 单条数据
     */
    public BaseResult<BizLabel> queryById(Long id) {
        BizLabel label = baseMapper.selectById(id);
        // 标签属于其它组织时按无数据处理，避免用其它组织的id查看标签
        if (Objects.isNull(label) || !Objects.equals(label.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        if (Objects.nonNull(label.getCreateBy())) {
            SysUser userById = userQueryService.getUserById(label.getCreateBy());
            if (userById != null) {
                label.setCreateName(userById.getRealName());
            }
        }
        label.setTypeList(Arrays.stream(label.getType().split(StrPool.COMMA)).map(Integer::parseInt).toList());
        return BaseResult.ofSuccess(label);
    }

    /**
     * 新增标签
     *
     * @param label 实体
     * @return 新增结果
     */
    public BaseResult<BizLabel> insert(BizLabel label) {
        SecurityUserInfo userInfo = SecurityUtil.getUser();
        Long defaultOrgId = userInfo.getOrgId();
        // 查询当前组织最大排序号
        Integer maxSort = baseMapper.getMaxSort(defaultOrgId);
        if (maxSort == null) {
            maxSort = 0;
        }
        label.setId(IdWorker.getId());
        label.setOrgId(defaultOrgId);
        label.setSort(maxSort + 1);
        label.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        label.setType(CollUtil.join(label.getTypeList(), StrPool.COMMA));
        baseMapper.insert(label);
        return BaseResult.ofSuccess(label);
    }

    /**
     * 编辑标签
     *
     * @param label 实体
     * @return 编辑结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> edit(BizLabel label) {
        BizLabel oldLabel = getById(label.getId());
        if (Objects.isNull(oldLabel)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        if (!label.getTypeList().contains(BizLabelTypeEnum.ORDER_LABEL.getType())) {
            relationService.deleteByLabelIdAndObjType(oldLabel.getId(), BizLabelTypeEnum.ORDER_LABEL.getType(), user.getOrgId());
        }
        if (!label.getTypeList().contains(BizLabelTypeEnum.PRODUCT_LABEL.getType())) {
            relationService.deleteByLabelIdAndObjType(oldLabel.getId(), BizLabelTypeEnum.PRODUCT_LABEL.getType(), user.getOrgId());
        }
        BeanUtil.copyProperties(label, oldLabel);
        oldLabel.setType(CollUtil.join(label.getTypeList(), StrPool.COMMA));
        int i = baseMapper.updateById(oldLabel);
        return BaseResult.ofSuccess(i);
    }

    /**
     * 删除标签
     *
     * @param ids 主键
     * @return 删除是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> deleteByIds(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        boolean b = removeBatchByIds(ids);
        if (b) {
            Long orgId = SecurityUtil.getUser().getOrgId();
            relationService.deleteByLabelIds(ids, orgId);
        }
        return BaseResult.ofSuccess(b);
    }

    /**
     * 查询标签分页列表
     *
     * @param searchVo 筛选条件
     * @return 查询结果
     */
    public Page<BizLabel> getPage(BizLabelSearchVo searchVo) {
        int pageNum = searchVo.getPageNum();
        int pageSize = searchVo.getPageSize();
        Page<BizLabel> page = new Page<>(pageNum, pageSize);
        SecurityUserInfo user = SecurityUtil.getUser();
        searchVo.setOrgId(user.getOrgId());
        if (ObjectUtil.isNotNull(searchVo.getEndTime())) {
            searchVo.setEndTime(DateUtil.endOfDay(searchVo.getEndTime()));
        }
        Page<BizLabel> labelPage = baseMapper.getList(searchVo, page);
        if (CollUtil.isNotEmpty(labelPage.getRecords())) {
            labelPage.getRecords().forEach(label -> {
                if (CharSequenceUtil.isBlank(label.getType())) {
                    return;
                }
                label.setTypeList(Arrays.stream(label.getType().split(StrPool.COMMA)).map(Integer::parseInt).toList());
            });
        }
        return labelPage;
    }

    public List<SysUserListVo> getCreatorFunnel(BizLabelSearchVo searchVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        searchVo.setOrgId(user.getOrgId());
        if (ObjectUtil.isNotNull(searchVo.getEndTime())) {
            searchVo.setEndTime(DateUtil.endOfDay(searchVo.getEndTime()));
        }
        return baseMapper.getCreatorFunnel(searchVo);
    }

    /**
     * 查询标签列表
     *
     * @param searchVo 筛选条件
     * @return 查询结果
     */
    public List<BizLabel> getList(BizLabelSearchVo searchVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        searchVo.setOrgId(user.getOrgId());
        return baseMapper.getList(searchVo);
    }

    /**
     * 标签排序
     *
     * @param sortVo 筛选条件
     * @return 查询结果
     */
    public Boolean sort(List<BizLabel> sortVo) {
        if (CollUtil.isEmpty(sortVo)) {
            return false;
        }
        doSort(sortVo);
        return super.updateBatchById(sortVo);
    }


    /**
     * 对给定的SortVo列表进行排序
     *
     * @param sortVos 需要排序的SortVo列表
     */
    private void doSort(List<BizLabel> sortVos) {
        List<Integer> sorts = sortVos.stream().map(BizLabel::getSort).filter(Objects::nonNull).toList();
        // 从sortVos列表中提取出所有的sort值，并将其存储到sorts列表中
        AtomicInteger minSort = new AtomicInteger(0);
        if (CollUtil.isNotEmpty(sorts)) {
            minSort.set(CollUtil.max(sorts));
        }
        for (BizLabel sortVo : sortVos) {
            sortVo.setSort(minSort.get());
            minSort.getAndDecrement();
        }
    }

    public void addTag(BizLabelAddVo reqVo) {
        Long objId = reqVo.getObjId();
        SecurityUserInfo user = SecurityUtil.getUser();
        relationService.deleteByObjIds(CollUtil.toList(objId));
        List<BizLabelRelation> labels = reqVo.getLabels();
        if (CollUtil.isNotEmpty(labels)) {
            labels.forEach(label -> {
                label.setObjId(objId);
                label.setObjType(reqVo.getObjType());
            });
            relationService.buildAndSaveAll(labels, user);
        }
    }


    @Transactional(rollbackFor = Exception.class)
    public void addBatchTag(List<BizLabelAddVo> labelAddVos) {
        if (CollUtil.isEmpty(labelAddVos)) {
            return;
        }
        List<Long> objIds = labelAddVos.stream().map(BizLabelAddVo::getObjId).toList();
        relationService.deleteByObjIds(objIds);
        List<BizLabelRelation> addLabels = new ArrayList<>();
        labelAddVos.forEach(labelAddVo -> {
            List<BizLabelRelation> labels = labelAddVo.getLabels();
            if (CollUtil.isEmpty(labels)) {
                return;
            }
            labels.forEach(label -> {
                label.setObjId(labelAddVo.getObjId());
                label.setObjType(labelAddVo.getObjType());
            });
            addLabels.addAll(labels);
        });
        if (CollUtil.isNotEmpty(addLabels)) {
            relationService.buildAndSaveAll(addLabels, SecurityUtil.getUser());
        }
    }


}
