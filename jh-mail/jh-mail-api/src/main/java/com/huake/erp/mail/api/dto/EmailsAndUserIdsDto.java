package com.huake.erp.mail.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Set;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class EmailsAndUserIdsDto implements Serializable {
    private Set<String> emails;
    private Set<Long> userIds;
}
