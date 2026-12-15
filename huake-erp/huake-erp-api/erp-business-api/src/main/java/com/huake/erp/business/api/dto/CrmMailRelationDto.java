package com.huake.erp.business.api.dto;

import com.huake.erp.model.system.vo.mail.MailFollowedVo;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;
import java.util.Set;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Data
public class CrmMailRelationDto implements Serializable {

    private Set<String> emailList;

    private List<MailFollowedVo> mailFollowedVos;

    private Long orgId;

    private Long tenantId;
}
