package com.huake.erp.business.service.print;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.business.print.enity.PrintSaleUser;
import com.huake.erp.mail.api.feign.RemoteMailAccountInfoService;
import com.huake.erp.mail.api.dto.MailAccountInfoDto;
import com.huake.erp.mail.api.enums.MailAccountTypeEnum;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.user.annotation.PrintTemplateData;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.ICommonPrintService;
import com.huake.erp.user.service.SysUserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;

@Slf4j
@Service
@PrintTemplateData(billType = SysRuleBillCodeEnum.NONE, dataCode = "commonSaleUser")
public class PrintSaleUserService implements ICommonPrintService {
    @Resource
    private RemoteMailAccountInfoService remoteMailAccountInfoService;
    @Resource
    private SysUserService userService;

    @Override
    public Object getPrintData(PrintModel model) {
        Long printSaleUserId = model.getPrintSaleUserId();
        SysUser sysUser = userService.getById(printSaleUserId);
        PrintSaleUser printSaleUser = new PrintSaleUser();
        if (Objects.nonNull(sysUser)) {
            printSaleUser.setSaleUserCnName(sysUser.getRealName());
            printSaleUser.setSaleUserEnName(sysUser.getUserEnName());
            printSaleUser.setSaleUserPhone(sysUser.getPhoneNumber());

            List<MailAccountInfoDto> accountInfos = remoteMailAccountInfoService.getMailAccountByUserId(printSaleUserId).getData();
            String email = "";
            if (CollUtil.isNotEmpty(accountInfos)) {
                List<MailAccountInfoDto> majorAccountInfos = accountInfos.stream().filter(a -> a.getAccountType() == MailAccountTypeEnum.MAJOR.getKey()).toList();
                if (CollUtil.isNotEmpty(majorAccountInfos)) {
                    email = majorAccountInfos.get(0).getAccountNo();
                    printSaleUser.setMajorEmail(email);
                }
                List<MailAccountInfoDto> workAccountInfos = accountInfos.stream().filter(a -> a.getAccountType() == MailAccountTypeEnum.WORK.getKey()).toList();
                if (CollUtil.isNotEmpty(workAccountInfos)) {
                    email = workAccountInfos.get(0).getAccountNo();
                    printSaleUser.setWorkEmail(email);
                }
                List<MailAccountInfoDto> personalAccountInfos = accountInfos.stream().filter(a -> a.getAccountType() == MailAccountTypeEnum.PERSONAL.getKey()).toList();
                if (CollUtil.isNotEmpty(personalAccountInfos)) {
                    email = personalAccountInfos.get(0).getAccountNo();
                    printSaleUser.setPersonalEmail(email);
                }
                List<MailAccountInfoDto> teamAccountInfos = accountInfos.stream().filter(a -> a.getAccountType() == MailAccountTypeEnum.TEAM.getKey()).toList();
                if (CollUtil.isNotEmpty(teamAccountInfos)) {
                    printSaleUser.setTeamEmail(teamAccountInfos.get(0).getAccountNo());
                }
            }
            printSaleUser.setSaleUserEmail(email);
        }
        return printSaleUser;
    }
}
