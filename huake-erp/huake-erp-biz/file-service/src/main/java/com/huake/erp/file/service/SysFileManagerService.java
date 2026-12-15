package com.huake.erp.file.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.co.vo.resp.plan.CoPlanManagePageRespVo;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.dao.SysFileManagerMapper;
import com.huake.erp.file.util.FileObjTypeContext;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.vo.req.FileManagePageReqVo;
import com.huake.erp.file.vo.resp.FileCountRespVo;
import com.huake.erp.file.vo.resp.FileFunnelRespVo;
import com.huake.erp.file.vo.resp.FileFunnelVo;
import com.huake.erp.file.vo.resp.FileManagePageRespVo;
import com.huake.erp.file.vo.resp.FileObjIdObjTypeVo;
import com.huake.erp.file.vo.resp.FileObjVo;
import com.huake.erp.model.base.enums.FileAutEnum;
import com.huake.erp.model.base.enums.FileManageEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.Future;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 文件管理 service
 *
 * @author xiaokang
 * @since 2024-07-18
 */
@Slf4j
@Service
public class SysFileManagerService {

    @Resource
    private SysFileManagerMapper fileManagerMapper;


    @Resource(name = "threadPoolTaskExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;

    @Resource
    private FileObjTypeContext fileObjTypeContext;

    private static final List<Integer> CAN_RENAME_LIST = new ArrayList<>();
    private static final List<Integer> CAN_NOT_RENAME_LIST = new ArrayList<>();


    static {
        for (FileObjTypeEnum objTypeEnum : FileObjTypeEnum.values()) {
            if (Boolean.TRUE.equals(objTypeEnum.getCanRename())) {
                CAN_RENAME_LIST.add(objTypeEnum.getObjType());
                continue;
            }
            CAN_NOT_RENAME_LIST.add(objTypeEnum.getObjType());
        }
    }

    /**
     * 获取所有文件列表信息
     *
     * @param req 请求参数
     * @return 文件列表信息
     */
    public BaseResult<Page<FileManagePageRespVo>> queryAllFilePage(FileManagePageReqVo req) {
        setTimeRange(req);
        Page<CoPlanManagePageRespVo> page = new Page<>(req.getPageNum(), req.getPageSize());
        setQueryObjType(req);
        Page<FileManagePageRespVo> result = fileManagerMapper.queryAllFilePageNew(page, req);
        //数据清洗,增加业务单据编号
        List<FileManagePageRespVo> records = result.getRecords();
        Map<Long, FileTypeModel> codeData = getObjTypeToCode(records);
        for (FileManagePageRespVo data : records) {
            if (data.getFileRelatedType() == null) {
                data.setFileRelatedName(FileManageEnum.NOTHING_DATA.getPlateName());
            }
            if (CharSequenceUtil.isBlank(data.getObjId())) {
                continue;
            }
            String[] objIdArr = data.getObjId().split(",");
            for (String s : objIdArr) {
                Long id = Convert.toLong(s);
                if (id != null) {
                    FileTypeModel model = codeData.get(id);
                    String code = data.getCode();
                    if (StringUtils.isNotBlank(code)) {
                        if (model != null) {
                            data.setCode(code + "," + model.getCode());
                        } else {
                            data.setCode(code);
                        }
                    } else {
                        if (model != null) {
                            data.setCode(model.getCode());
                        } else {
                            data.setCode("");
                        }
                    }
                }
            }
        }
        return BaseResult.ofSuccess(result);
    }

    private static void setTimeRange(FileManagePageReqVo req) {
        if (Objects.nonNull(req.getStartTime())) {
            req.setStartTime(DateUtil.beginOfDay(req.getStartTime()));
        } else {
            req.setStartTime(DateUtil.beginOfDay(DateUtil.offsetDay(new Date(), -90)));
        }
        if (Objects.nonNull(req.getEndTime())) {
            req.setEndTime(DateUtil.endOfDay(req.getEndTime()));
        } else {
            req.setEndTime(DateUtil.endOfDay(new Date()));
        }
    }

    private static void setQueryObjType(FileManagePageReqVo req) {
        Integer queryType = req.getQueryType();
        if (FileManageEnum.ALL_FILE.getValue().equals(queryType)) {
            return;
        }
        if (FileManageEnum.FILE_DATA.getValue().equals(queryType)) {
            req.setObjTypeList(CAN_RENAME_LIST);
        } else if (FileManageEnum.ATTACHMENT_DATA.getValue().equals(queryType)) {
            req.setObjTypeList(CAN_NOT_RENAME_LIST);
        }
        setTimeRange(req);
    }

    /**
     * 获取objType对应业务编码关系
     *
     * @param records 分页数据集合
     */
    private Map<Long, FileTypeModel> getObjTypeToCode(List<FileManagePageRespVo> records) {
        Map<Long, FileTypeModel> codeData = new HashMap<>();
        if (CollUtil.isEmpty(records)) {
            return codeData;
        }
        Map<Integer, List<Long>> objTypeToIds = new HashMap<>();
        List<Long> fileIds = records.stream().map(FileManagePageRespVo::getFileId).toList();
        List<FileObjVo> fileObjVos = fileManagerMapper.getFileObjVos(fileIds);
        Map<Long, FileObjVo> objMap = fileObjVos.stream().collect(Collectors.toMap(FileObjVo::getFileId, Function.identity()));
        records.forEach(vo -> {
            FileObjVo fileObjVo = objMap.get(vo.getFileId());
            if (fileObjVo == null) {
                return;
            }
            List<FileObjIdObjTypeVo> objVos = fileObjVo.getObjVos();
            if (CollUtil.isEmpty(objVos)) {
                return;
            }
            vo.setObjId(objVos.stream().map(FileObjIdObjTypeVo::getObjId).map(Object::toString).collect(Collectors.joining(", ")));
            vo.setObjType(objVos.stream().map(FileObjIdObjTypeVo::getObjType).map(Object::toString).collect(Collectors.joining(", ")));
            //构建objType和objId的映射关系
            for (FileObjIdObjTypeVo objVo : objVos) {
                Integer objType = objVo.getObjType();
                Long objId = objVo.getObjId();
                if (objType != null && objId != null) {
                    if (objTypeToIds.containsKey(objType)) {
                        List<Long> temp = objTypeToIds.get(objType);
                        temp.add(objId);
                        objTypeToIds.put(objType, temp);
                    } else {
                        List<Long> temp = new ArrayList<>();
                        temp.add(objId);
                        objTypeToIds.put(objType, temp);
                    }
                }
            }
        });
        objTypeToIds.forEach((key, value) -> {
            IFileObjService bizInterface = fileObjTypeContext.getBizInterface(key);
            if (bizInterface != null) {
                Set<FileTypeModel> objCode = bizInterface.getObjCode(value);
                for (FileTypeModel data : objCode) {
                    codeData.put(data.getObjId(), data);
                }
            }
        });
        return codeData;
    }


    /**
     * @return 各类型文件个数
     */
    public BaseResult<FileCountRespVo> queryFileCount(FileManagePageReqVo pageReqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long tenantId = user.getTenantId();
        Long orgId = user.getOrgId();
        FileManagePageReqVo reqVo = BeanUtil.copyProperties(pageReqVo, FileManagePageReqVo.class);
        reqVo.setTenantId(tenantId);
        reqVo.setOrgId(orgId);
        setTimeRange(reqVo);
        FileCountRespVo result = new FileCountRespVo();
        FileCountRespVo fileCountRespVo = fileManagerMapper.queryFileCount(reqVo);
        if (Objects.nonNull(fileCountRespVo)) {
            BeanUtil.copyProperties(fileCountRespVo, result);
        }

        List<Future<Void>> futures = new ArrayList<>();
        Future<Void> futureFile = threadPoolTaskExecutor.submit(() -> {
            //查询文件个数
            FileManagePageReqVo req = BeanUtil.copyProperties(reqVo, FileManagePageReqVo.class);
            req.setQueryType(FileManageEnum.FILE_DATA.getValue());
            setQueryObjType(req);
            req.setTenantId(tenantId);
            req.setOrgId(orgId);
            result.setFileCount(fileManagerMapper.fileCount(req));
            return null;
        });
        futures.add(futureFile);
        Future<Void> futureAttachment = threadPoolTaskExecutor.submit(() -> {
            //查询所有附件个数
            FileManagePageReqVo req = BeanUtil.copyProperties(reqVo, FileManagePageReqVo.class);
            req.setTenantId(tenantId);
            req.setQueryType(FileManageEnum.ATTACHMENT_DATA.getValue());
            req.setOrgId(orgId);
            setQueryObjType(req);
            result.setAttachmentCount(fileManagerMapper.fileCount(req));
            return null;
        });
        futures.add(futureAttachment);
        // 等待所有任务完成
        try {
            for (Future<Void> future : futures) {
                future.get();
            }
        } catch (Exception e) {
            log.error("queryFileCount.error", e);
        }
        return BaseResult.ofSuccess(result);
    }


    /**
     * 获取漏斗数据
     *
     * @return 漏斗数据
     */
    public BaseResult<FileFunnelRespVo> funnel(FileManagePageReqVo req) {
        FileFunnelRespVo result = new FileFunnelRespVo();
        result.setTypeFunnel(fileManagerMapper.funnel(req));
        //遍历漏斗数据替换空值
        List<FileFunnelVo> typeFunnel = result.getTypeFunnel();
        List<FileFunnelVo> typeFunnelAdd = new ArrayList<>();
        for (int i = typeFunnel.size() - 1; i >= 0; i--) {
            FileFunnelVo funnel = typeFunnel.get(i);
            if (funnel == null) {
//                FileFunnelVo vo = new FileFunnelVo();
//                vo.setValue(0L);
//                vo.setLabel(FileAutEnum.NOTHING.getPlateName());
//                typeFunnelAdd.add(vo);
                typeFunnel.remove(i);
            } else {
                if (funnel.getValue() == null) {
                    funnel.setValue(0L);
                }
                if (StringUtils.isBlank(funnel.getLabel()) ||
                        FileAutEnum.NULL.getPlateName().equals(funnel.getLabel())) {
                    funnel.setLabel(FileAutEnum.NOTHING.getPlateName());
                }
            }
        }
        if (!typeFunnelAdd.isEmpty()) {
            typeFunnel.addAll(typeFunnelAdd);
        }
        return BaseResult.ofSuccess(result);
    }

    public BaseResult<List<UserIdName>> creatorFunnel(FileManagePageReqVo req) {
        setTimeRange(req);
        setQueryObjType(req);
        List<UserIdName> result = fileManagerMapper.creatorFunnel(req);
        return BaseResult.ofSuccess(result);
    }
}
