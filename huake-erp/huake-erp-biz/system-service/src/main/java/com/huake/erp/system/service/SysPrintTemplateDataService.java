package com.huake.erp.system.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.model.system.entity.SysPrintTemplateData;
import com.huake.erp.model.system.entity.SysPrintTemplateDataColumn;
import com.huake.erp.model.system.vo.req.SysPrintDataReq;
import com.huake.erp.model.system.vo.req.SysPrintDictionaryReq;
import com.huake.erp.model.system.vo.resp.SysPrintDictionaryResp;
import com.huake.erp.model.system.vo.resp.SysPrintTemplateDataColumnDictionaryVo;
import com.huake.erp.model.system.vo.resp.SysPrintTemplateDataColumnVo;
import com.huake.erp.system.dao.SysPrintTemplateDataMapper;
import com.huake.erp.user.util.PrintTemplateUtil;
import org.apache.commons.compress.utils.Lists;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 打印模板-数据源
 *
 * @author wangkai
 * @since 2023-08-10
 */
@Service
public class SysPrintTemplateDataService extends ServiceImpl<SysPrintTemplateDataMapper, SysPrintTemplateData> {

    private static final String APPROVE_LIST_CODE = "approveList";
    private static final String[][] APPROVE_COLUMN_INFOS = {
            {"displayName1", "第一个审批人节点"},
            {"signature1", "第一个审批人签名"},
            {"displayName2", "第二个审批人节点"},
            {"signature2", "第二个审批人签名"},
            {"displayName3", "第三个审批人节点"},
            {"signature3", "第三个审批人签名"}
    };

    /**
     * 查询打印模板数据源
     *
     * @param billId 单据ID
     * @return 数据源
     */
    public List<SysPrintTemplateData> listData(Long billId) {
        return baseMapper.selectList(new LambdaQueryWrapper<SysPrintTemplateData>()
                .eq(SysPrintTemplateData::getBillId, billId)
                .or()
                .eq(SysPrintTemplateData::getBillId, -1L));
    }

    /**
     * 查询打印模板数据源
     *
     * @param billId   单据ID
     * @param codeList 数据源代码list
     * @return 数据源
     */
    public List<SysPrintTemplateData> listData(Long billId, List<String> codeList) {
        List<Long> billIdList = CollUtil.toList(billId, -1L);
        return baseMapper.selectList(new LambdaQueryWrapper<SysPrintTemplateData>()
                .in(SysPrintTemplateData::getBillId, billIdList)
                .in(SysPrintTemplateData::getDataCode, codeList));
    }

    /**
     * 查询打印模板数据源
     *
     * @param billId   单据ID
     * @param nameList 数据源名称list
     * @return 数据源
     */
    public List<SysPrintTemplateData> listDataByName(Long billId, List<String> nameList) {
        List<Long> billIdList = CollUtil.toList(billId, -1L);
        return baseMapper.selectList(new LambdaQueryWrapper<SysPrintTemplateData>()
                .in(SysPrintTemplateData::getBillId, billIdList)
                .in(SysPrintTemplateData::getDataName, nameList).orderByDesc(SysPrintTemplateData::getBillId));
    }


    /**
     * 查询打印模板数据源字段
     *
     * @param req 查询条件
     * @return result
     */
    public List<SysPrintTemplateDataColumnVo> listTree(SysPrintDataReq req) {
        SysPrintTemplateData printTemplateData = baseMapper.selectOne(
                new LambdaQueryWrapper<SysPrintTemplateData>()
                        .eq(SysPrintTemplateData::getTemplateDataId, req.getDataId()));
        List<SysPrintTemplateDataColumn> list = baseMapper.listAll(req);
        List<SysPrintTemplateDataColumnVo> voList = BeanUtil.copyToList(list, SysPrintTemplateDataColumnVo.class);
        voList.forEach(c -> {
            if (!Objects.equals(c.getParentId(), 0L)) {
                c.setColumnCode(c.getPrefixCode() + PrintTemplateUtil.COLUMN_SPLIT_STR + c.getColumnCode());
            }
            c.setColumnCode(printTemplateData.getDataCode() + PrintTemplateUtil.COLUMN_SPLIT_STR + c.getColumnCode());
        });
        appendApproveColumnVo4ListTree(voList, printTemplateData);

        voList = voList.stream().filter(v ->
                !v.getIsArray() || v.getColumnCode().startsWith(req.getColumnCode())
        ).toList();


        Map<Long, List<SysPrintTemplateDataColumnVo>> parentMap = voList.stream()
                .collect(Collectors.groupingBy(SysPrintTemplateDataColumnVo::getParentId));

        List<SysPrintTemplateDataColumnVo> tree = new ArrayList<>();

        for (SysPrintTemplateDataColumnVo c : voList) {
            if (Objects.equals(c.getParentId(), 0L)) {
                recursionPackageChildren(c, parentMap);
                tree.add(c);
            }
        }
        return tree;
    }


    /**
     * 根据数据源id查询所有的数据映射
     *
     * @param req 查询打印单据模板词典vo
     * @return 封装完成的数据模板Resp
     */
    public List<SysPrintDictionaryResp> dataDictionary(SysPrintDictionaryReq req) {
        Long billId = req.getBillId();
        // 查询数据源
        List<SysPrintTemplateData> tmpDataList = this.listDataById(billId);

        List<SysPrintTemplateDataColumnDictionaryVo> columnVoList = Lists.newArrayList();

        for (SysPrintTemplateData templateData : tmpDataList) {
            //单据名称
            String dataName = templateData.getDataName();

            SysPrintDataReq printDataReq = new SysPrintDataReq();
            printDataReq.setDataId(templateData.getTemplateDataId());

            List<SysPrintTemplateDataColumnDictionaryVo> dataColumnList = this.listProcessDataColumn(printDataReq);
            if (CollUtil.isNotEmpty(dataColumnList)) {
                this.updateColumnNamesWithHierarchy(dataColumnList, dataName);
                columnVoList.addAll(dataColumnList);
            }
        }


        List<SysPrintTemplateDataColumnDictionaryVo> filterColumnList = columnVoList;
        if (StringUtils.isNotEmpty(req.getKeyword())) {
            filterColumnList = this.filterByKeyword(columnVoList, req.getKeyword());
        }

        List<SysPrintDictionaryResp> resp = Lists.newArrayList();
        traverseColumns(filterColumnList, 1, resp);
        return resp;
    }


    /**
     * 过滤有关键字的数据
     *
     * @param columns 查询出的表单全数据
     * @param keyword 过滤关键字
     * @return 过滤出的数据
     */
    public List<SysPrintTemplateDataColumnDictionaryVo> filterByKeyword(List<SysPrintTemplateDataColumnDictionaryVo> columns, String keyword) {
        List<SysPrintTemplateDataColumnDictionaryVo> filteredColumns = new ArrayList<>();

        for (SysPrintTemplateDataColumnDictionaryVo column : columns) {
            // 检查columnName和createName是否包含关键词
            if (column.getColumnName().contains(keyword) || column.getCreateName().contains(keyword)) {
                // 如果当前节点匹配，则将其加入结果列表
                filteredColumns.add(column);
            }

            // 递归检查子节点
            if (!CollectionUtil.isEmpty(column.getChildren())) {
                filteredColumns.addAll(filterByKeyword(column.getChildren(), keyword));
            }

        }

        return filteredColumns;
    }


    /**
     * 根据id查询打印模板数据源
     *
     * @param billId 单据ID
     * @return 数据源
     */
    public List<SysPrintTemplateData> listDataById(Long billId) {
        return baseMapper.selectList(new LambdaQueryWrapper<SysPrintTemplateData>()
                .eq(SysPrintTemplateData::getBillId, billId));
    }


    /**
     * 遍历数据单据字段所有的数据
     *
     * @param columns 数据单据字段list
     * @param level   层级编号
     * @param resp    添加到的返回集合
     */
    public void traverseColumns(List<SysPrintTemplateDataColumnDictionaryVo> columns, int level, List<SysPrintDictionaryResp> resp) {
        // 遍历当前层级的所有元素
        for (SysPrintTemplateDataColumnDictionaryVo column : columns) {
            SysPrintDictionaryResp dictionaryResp = new SysPrintDictionaryResp();
            dictionaryResp.setCreateName(column.getCreateName());
            dictionaryResp.setFieldCode(column.getColumnName());
            dictionaryResp.setCreateTime(column.getCreateTime());
            if (!resp.contains(dictionaryResp)) {
                resp.add(dictionaryResp);
            }

            // 如果当前元素有子节点，则递归调用本方法处理下一层级
            if (column.getChildren() != null && !column.getChildren().isEmpty()) {
                traverseColumns(column.getChildren(), level + 1, resp);
            }
        }
    }


    /**
     * 递归封装父子集
     *
     * @param parent    父级
     * @param parentMap 以parentId分组的所有数据
     */
    private void recursionPackageChildren(
            SysPrintTemplateDataColumnVo parent,
            Map<Long, List<SysPrintTemplateDataColumnVo>> parentMap) {
        List<SysPrintTemplateDataColumnVo> children = parentMap.getOrDefault(parent.getDataColumnId(),
                new ArrayList<>());
        parent.setChildren(children);
        for (SysPrintTemplateDataColumnVo p : children) {
            recursionPackageChildren(p, parentMap);
        }
    }

    /**
     * 递归封装父子集
     *
     * @param parent    父级
     * @param parentMap 以parentId分组的所有数据
     */
    private void recursionPackageChildren(
            SysPrintTemplateDataColumnDictionaryVo parent,
            Map<Long, List<SysPrintTemplateDataColumnDictionaryVo>> parentMap) {
        List<SysPrintTemplateDataColumnDictionaryVo> children = parentMap.getOrDefault(parent.getDataColumnId(),
                new ArrayList<>());
        parent.setChildren(children);
        for (SysPrintTemplateDataColumnDictionaryVo p : children) {
            recursionPackageChildren(p, parentMap);
        }
    }

    public List<SysPrintTemplateDataColumnVo> listTree4Print(SysPrintDataReq req) {
        List<SysPrintTemplateDataColumn> list = baseMapper.listAll(req);
        List<SysPrintTemplateDataColumnVo> voList = BeanUtil.copyToList(list, SysPrintTemplateDataColumnVo.class);
        voList.forEach(c -> {
            if (!Objects.equals(c.getParentId(), 0L)) {
                c.setColumnCode(c.getColumnCode());
            }
            c.setColumnCode(c.getColumnCode());
        });
        List<Long> dataIds = CollUtil.isNotEmpty(req.getDataIds()) ? req.getDataIds() : CollUtil.toList(req.getDataId());
        appendApproveColumnVo4Print(voList, dataIds);
        if (StringUtils.isNotEmpty(req.getColumnCode())) {
            voList = voList.stream().filter(v ->
                    !v.getIsArray() || v.getColumnCode().startsWith(req.getColumnCode())
            ).toList();
        }

        Map<Long, List<SysPrintTemplateDataColumnVo>> parentMap = voList.stream()
                .collect(Collectors.groupingBy(SysPrintTemplateDataColumnVo::getParentId));

        List<SysPrintTemplateDataColumnVo> tree = new ArrayList<>();

        for (SysPrintTemplateDataColumnVo c : voList) {
            if (Objects.equals(c.getParentId(), 0L)) {
                recursionPackageChildren(c, parentMap);
                tree.add(c);
            }
        }
        return tree;
    }


    public void updateColumnNamesWithHierarchy(List<SysPrintTemplateDataColumnDictionaryVo> columns, String prefix) {
        for (SysPrintTemplateDataColumnDictionaryVo column : columns) {
            // 构建当前层级的columnName，包括prefix和当前层的名称
            StringBuilder columnNameBuilder = new StringBuilder((prefix.isEmpty() ? "" : prefix + "-") + column.getColumnName());

            // 递归处理子层级，同时传递更新的prefix
            if (column.getChildren() != null && !column.getChildren().isEmpty()) {
                updateColumnNamesWithHierarchy(column.getChildren(), columnNameBuilder.toString());
            }

            // 更新当前column的columnName
            column.setColumnName(columnNameBuilder.toString());
        }
    }


    /**
     * 查询打印模板数据
     *
     * @param req 查询打印模板数据源字段
     * @return list 打印模板字典vo
     */
    private List<SysPrintTemplateDataColumnDictionaryVo> listProcessDataColumn(SysPrintDataReq req) {
        //查出
        List<SysPrintTemplateDataColumnDictionaryVo> volist = baseMapper.dataDictionary(req);
        volist.forEach(c -> {
            if (!Objects.equals(c.getParentId(), 0L)) {
                c.setColumnCode(c.getColumnCode());
            }
            c.setColumnCode(c.getColumnCode());
        });
        if (StringUtils.isNotEmpty(req.getColumnCode())) {
            volist = volist.stream().filter(v ->
                    !v.getIsArray() || v.getColumnCode().startsWith(req.getColumnCode())
            ).toList();

        }
        Map<Long, List<SysPrintTemplateDataColumnDictionaryVo>> parentMap = volist.stream()
                .collect(Collectors.groupingBy(SysPrintTemplateDataColumnDictionaryVo::getParentId));

        List<SysPrintTemplateDataColumnDictionaryVo> tree = new ArrayList<>();

        for (SysPrintTemplateDataColumnDictionaryVo c : volist) {
            if (Objects.equals(c.getParentId(), 0L)) {
                recursionPackageChildren(c, parentMap);
                tree.add(c);
            }
        }
        return tree;
    }


    /**
     * 递归方法，用于构建key为"上级字段名称.自己字段名称"，value为"自己的字段代码"的Map。
     *
     * @param vo 当前处理的SysPrintTemplateDataColumnVo对象
     * @return 构建的Map
     */
    public Map<String, String> buildCodeMap(SysPrintTemplateDataColumnVo vo, String billCode, String billName) {
        Map<String, String> codeMap = new HashMap<>();

        String currentKey = billName + "-" + vo.getColumnName();
        String currentCode = billCode + "-" + vo.getColumnCode();

        codeMap.put(currentKey, currentCode);
        if (vo.getChildren() != null && !vo.getChildren().isEmpty()) {
            for (SysPrintTemplateDataColumnVo child : vo.getChildren()) {
                codeMap.putAll(buildCodeMap(child, currentCode, currentKey));
            }
        }
        return codeMap;
    }

    private void appendApproveColumnVo4ListTree(List<SysPrintTemplateDataColumnVo> voList, SysPrintTemplateData printTemplateData) {
        if (!isBizTemplateData(printTemplateData) || Objects.isNull(printTemplateData.getTemplateDataId())) {
            return;
        }
        String dataCode = printTemplateData.getDataCode();
        String approveListCode = dataCode + PrintTemplateUtil.COLUMN_SPLIT_STR + APPROVE_LIST_CODE;
        SysPrintTemplateDataColumnVo parent = findApproveColumnVo(voList, printTemplateData.getTemplateDataId(), approveListCode);
        if (Objects.isNull(parent)) {
            return;
        }
        // 审批记录为逐行明细式（如自定义表单，数据库已配置真实子列）时，不再追加固定槽位虚拟列，避免设计器出现无效字段
        if (hasDbChildColumn(voList, parent.getDataColumnId())) {
            return;
        }
        for (int i = 0; i < APPROVE_COLUMN_INFOS.length; i++) {
            String childCode = approveListCode + PrintTemplateUtil.COLUMN_SPLIT_STR + APPROVE_COLUMN_INFOS[i][0];
            appendApproveChildColumnVo(voList, printTemplateData.getTemplateDataId(), parent.getDataColumnId(), childCode, APPROVE_COLUMN_INFOS[i][1], i);
        }
    }

    private void appendApproveColumnVo4Print(List<SysPrintTemplateDataColumnVo> voList, List<Long> dataIds) {
        if (CollUtil.isEmpty(dataIds)) {
            return;
        }
        List<Long> validDataIds = dataIds.stream().filter(Objects::nonNull).toList();
        if (CollUtil.isEmpty(validDataIds)) {
            return;
        }
        List<SysPrintTemplateData> templateDataList = this.listByIds(validDataIds);
        for (SysPrintTemplateData templateData : templateDataList) {
            if (!isBizTemplateData(templateData)) {
                continue;
            }
            Long dataId = templateData.getTemplateDataId();
            SysPrintTemplateDataColumnVo parent = findApproveColumnVo(voList, dataId, APPROVE_LIST_CODE);
            if (Objects.isNull(parent)) {
                continue;
            }
            // 审批记录为逐行明细式（数据库已配置真实子列）时，不再追加固定槽位虚拟列
            if (hasDbChildColumn(voList, parent.getDataColumnId())) {
                continue;
            }
            for (int i = 0; i < APPROVE_COLUMN_INFOS.length; i++) {
                appendApproveChildColumnVo(voList, dataId, parent.getDataColumnId(), APPROVE_COLUMN_INFOS[i][0], APPROVE_COLUMN_INFOS[i][1], i);
            }
        }
    }

    private SysPrintTemplateDataColumnVo findApproveColumnVo(List<SysPrintTemplateDataColumnVo> voList, Long dataId, String approveListCode) {
        return voList.stream()
                .filter(vo -> Objects.equals(vo.getDataId(), dataId))
                .filter(vo -> Objects.equals(vo.getColumnCode(), approveListCode)
                        || Objects.equals(vo.getColumnCode(), APPROVE_LIST_CODE))
                .findFirst()
                .orElse(null);
    }

    /**
     * 判断指定父列下是否已存在数据库真实配置的数据列
     * 虚拟列追加前调用，此时列表中的列均来自数据库查询，命中即为真实子列
     *
     * @param voList   数据源字段列表
     * @param parentId 父列ID
     * @return 存在返回true
     */
    private boolean hasDbChildColumn(List<SysPrintTemplateDataColumnVo> voList, Long parentId) {
        return voList.stream().anyMatch(vo -> Objects.equals(vo.getParentId(), parentId));
    }

    private void appendApproveChildColumnVo(List<SysPrintTemplateDataColumnVo> voList,
                                            Long dataId,
                                            Long parentId,
                                            String columnCode,
                                            String columnName,
                                            int sort) {
        boolean exists = voList.stream()
                .anyMatch(vo -> Objects.equals(vo.getDataId(), dataId)
                        && Objects.equals(vo.getParentId(), parentId)
                        && Objects.equals(vo.getColumnCode(), columnCode));
        if (!exists) {
            voList.add(buildApproveColumnVo(dataId, parentId, columnCode, columnName, false, sort));
        }
    }

    private SysPrintTemplateDataColumnVo buildApproveColumnVo(Long dataId,
                                                              Long parentId,
                                                              String columnCode,
                                                              String columnName,
                                                              boolean isArray,
                                                              int sort) {
        SysPrintTemplateDataColumnVo vo = new SysPrintTemplateDataColumnVo();
        vo.setDataColumnId(buildVirtualColumnId(dataId, columnCode));
        vo.setParentId(parentId);
        vo.setDataId(dataId);
        vo.setPrefixCode(APPROVE_LIST_CODE);
        vo.setColumnCode(columnCode);
        vo.setColumnName(columnName);
        vo.setIsArray(isArray);
        vo.setSort(sort);
        return vo;
    }

    private Long buildVirtualColumnId(Long dataId, String columnCode) {
        long hash = Math.abs((long) Objects.hash(dataId, columnCode));
        if (hash == 0) {
            hash = 1;
        }
        return -hash;
    }

    private boolean isBizTemplateData(SysPrintTemplateData templateData) {
        return Objects.nonNull(templateData) && !Objects.equals(templateData.getBillId(), -1L);
    }


}

