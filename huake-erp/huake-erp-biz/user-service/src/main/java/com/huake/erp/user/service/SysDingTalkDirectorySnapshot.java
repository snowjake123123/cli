package com.huake.erp.user.service;

import com.huake.erp.user.vo.resp.SysDingTalkDeptDto;
import com.huake.erp.user.vo.resp.SysDingTalkMemberDto;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * 钉钉通讯录完整快照
 *
 * @author lwk
 * @since 2026-08-03
 */
class SysDingTalkDirectorySnapshot {

    private final Map<Long, SysDingTalkDeptDto> departments = new LinkedHashMap<>();

    private final Map<String, SysDingTalkMemberDto> members = new LinkedHashMap<>();

    private final Map<String, Set<Long>> memberDeptIds = new LinkedHashMap<>();

    Map<Long, SysDingTalkDeptDto> getDepartments() {
        return departments;
    }

    Map<String, SysDingTalkMemberDto> getMembers() {
        return members;
    }

    Map<String, Set<Long>> getMemberDeptIds() {
        return memberDeptIds;
    }

    void addDepartment(SysDingTalkDeptDto department) {
        departments.putIfAbsent(department.getDeptId(), department);
    }

    void addMember(SysDingTalkMemberDto member, Long deptId) {
        members.putIfAbsent(member.getUserId(), member);
        memberDeptIds.computeIfAbsent(member.getUserId(), key -> new LinkedHashSet<>()).add(deptId);
    }

    int getRelationCount() {
        return memberDeptIds.values().stream().mapToInt(Set::size).sum();
    }
}
