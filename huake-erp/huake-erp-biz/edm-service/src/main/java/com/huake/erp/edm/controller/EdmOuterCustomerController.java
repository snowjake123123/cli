package com.huake.erp.edm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.edm.service.EdmOuterCustomerService;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.edm.entity.EdmOuterCustomer;
import com.huake.erp.model.edm.vo.EdmOuterCustomerPageVo;
import com.huake.erp.model.edm.vo.resp.EdmOuterCustomerUpsertVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.io.IOException;
import java.util.List;

/**
 * @author jiangzc
 * @since 2024-07-05
 */

@RestController
@RequestMapping(ApiUrlConstant.EDM_MAIL + "/edmOuterCustomer")
@Api(tags = "外部客户管理")
public class EdmOuterCustomerController {
    @Resource
    private EdmOuterCustomerService edmOuterCustomerService;

    @PostMapping("page")
    @ApiOperation("分页获取外部客户列表")
    public BaseResult<Page<EdmOuterCustomer>> page(@RequestBody EdmOuterCustomerPageVo edmOuterCustomerPageVo) {
        return BaseResult.ofSuccess(edmOuterCustomerService.getPage(edmOuterCustomerPageVo));
    }

    @PostMapping("upsert")
    @ApiOperation("快捷新增外部客群")
    @SysLog(value = "快捷新增/修改外部客群", logType = LogEnumType.UPSERT)
    public BaseResult<Object> upsert(@RequestBody EdmOuterCustomerUpsertVo insertVo) {
        return edmOuterCustomerService.upsert(insertVo);
    }

    @PostMapping("delete")
    @ApiOperation("删除外部客户")
    @SysLog(value = "删除外部客户", logType = LogEnumType.DEL)
    public BaseResult<Integer> delete(@RequestBody List<Long> ids) {
        return edmOuterCustomerService.deleteByIds(ids);
    }

    /**
     * 外部客户群组批量导入
     *
     * @param file 文件
     * @return 导入结果
     */
    @ApiOperation("外部客户群组批量导入")
    @PostMapping("batchImport")
    @SysLog(value = "外部客户群组批量导入/修改", logType = LogEnumType.UPSERT)
    public BaseResult<Object> batchImport(@RequestParam("file") MultipartFile file,
                                          @RequestParam("type") Integer type,
                                          @RequestParam(value = "groupId", required = false) Long groupId,
                                          @RequestParam("groupName") String groupName,
                                          @RequestParam("description") String description) throws IOException {
        return edmOuterCustomerService.batchImport(file, type, groupId, groupName, description);
    }

}
