package com.huake.erp.flashnote.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.huake.erp.co.dao.CoConferenceMgtMapper;
import com.huake.erp.co.entity.CoConferenceBaseInfo;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.flashnote.entity.FlashNote;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.service.SysUserQueryService;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Date;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 回写权限和导入会议的局部更新规则。 */
class FlashNoteMeetingWriterTest {
    @AfterEach
    void logout() {
        SecurityUtil.clearUser();
    }

    @Test
    void onlyEditorMayFillEmptyFieldsAndImportsDoNotSetTimes() {
        SecurityUtil.setUser(SecurityUserInfo.build(1L, 2L, 3L));
        var writer = new FlashNoteMeetingWriter();
        var meetings = mock(CoConferenceMgtMapper.class);
        var users = mock(SysUserQueryService.class);
        ReflectionTestUtils.setField(writer, "conferenceMapper", meetings);
        ReflectionTestUtils.setField(writer, "userQueryService", users);
        var note = new FlashNote();
        note.setContextType("MEETING");
        note.setContextId(8L);
        note.setSource("IMPORT");
        note.setTenantId(1L);
        note.setOrgId(2L);
        note.setTitle("主题");
        note.setCreateTime(new Date());
        note.setDurationSec(600);
        var meeting = new CoConferenceBaseInfo();
        meeting.setId(8L);
        meeting.setTenantId(1L);
        meeting.setOrgId(2L);
        meeting.setCreateBy(4L);
        meeting.setModeratorId(5L);
        when(meetings.selectById(8L)).thenReturn(meeting);
        assertNull(writer.writeBack(note, null, List.of()));
        verify(meetings, never()).update(any(), any());
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), CoConferenceBaseInfo.class);
        when(users.selectUsersImmediateLeadersManager(List.of(5L, 4L), 2L)).thenReturn(Set.of(3L));
        when(meetings.update(isNull(), any())).thenAnswer(call -> {
            LambdaUpdateWrapper<CoConferenceBaseInfo> update = call.getArgument(1);
            assertTrue(update.getSqlSet().contains("conference_theme"));
            assertFalse(update.getSqlSet().contains("time"));
            assertTrue(update.getSqlSegment().contains("conference_theme IS NULL"));
            return 1;
        });
        assertEquals("会议主题", writer.writeBack(note, null, List.of()));
    }
}
