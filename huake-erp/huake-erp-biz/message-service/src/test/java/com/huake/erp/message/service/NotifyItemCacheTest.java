package com.huake.erp.message.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.huake.erp.message.dao.MessageNotifyItemKeyMapper;
import com.huake.erp.message.dao.MessageNotifyItemMapper;
import com.huake.erp.message.entity.MessageNotifyItem;
import com.huake.erp.message.entity.MessageNotifyItemKey;
import com.huake.erp.message.vo.NotifyMenuNodeVo;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotifyItemCacheTest {

    @Mock
    private MessageNotifyItemMapper itemMapper;
    @Mock
    private MessageNotifyItemKeyMapper itemKeyMapper;
    @InjectMocks
    private NotifyItemCache cache;

    @BeforeEach
    void setUp() {
        if (TableInfoHelper.getTableInfo(MessageNotifyItem.class) == null) {
            TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), MessageNotifyItem.class);
        }
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void loadsItemsInSortOrderAndMapsKeys() {
        when(itemMapper.selectList(any())).thenReturn(List.of(item("FMS_01", "FMS", 601), item("CRM_01", "CRM", 101)));
        when(itemKeyMapper.selectList(any())).thenReturn(List.of(key("COLLECTION_CLAIM_MSG", "FMS_01"), key("ORPHAN_MSG", "GONE_01")));

        assertEquals(List.of("CRM_01", "FMS_01"), cache.listItems().stream().map(MessageNotifyItem::getItemCode).toList());
        assertEquals("FMS_01", cache.getByMsgKey("COLLECTION_CLAIM_MSG").getItemCode());
        assertNull(cache.getByMsgKey("ORPHAN_MSG"));
        assertEquals(List.of("FMS_01"), cache.listByGroup("FMS").stream().map(MessageNotifyItem::getItemCode).toList());
    }

    @Test
    void menusAreMappedToTopLevelModuleByParentChain() {
        Map<Long, Long> modules = NotifyItemCache.moduleByMenu(List.of(
                node(9L, 0L), node(90L, 9L), node(901L, 90L),
                node(7L, 0L), node(70L, 7L),
                node(500L, 499L),
                node(600L, 601L), node(601L, 600L)));

        assertEquals(9L, modules.get(9L));
        assertEquals(9L, modules.get(901L));
        assertEquals(7L, modules.get(70L));
        assertNull(modules.get(500L));
        assertNull(modules.get(600L));
    }

    @Test
    void failedLoadIsEmptyAndNotRetriedImmediately() {
        when(itemMapper.selectList(any())).thenThrow(new IllegalStateException("Unknown column 'section_name'"));

        assertTrue(cache.listItems().isEmpty());
        assertTrue(cache.listItems().isEmpty());
        verify(itemMapper, times(1)).selectList(any());
    }

    private static MessageNotifyItem item(String code, String group, int sort) {
        MessageNotifyItem item = new MessageNotifyItem();
        item.setItemCode(code);
        item.setGroupCode(group);
        item.setSort(sort);
        return item;
    }

    private static MessageNotifyItemKey key(String msgKey, String code) {
        MessageNotifyItemKey key = new MessageNotifyItemKey();
        key.setMessageKey(msgKey);
        key.setItemCode(code);
        return key;
    }

    private static NotifyMenuNodeVo node(Long menuId, Long parentId) {
        NotifyMenuNodeVo node = new NotifyMenuNodeVo();
        node.setMenuId(menuId);
        node.setParentId(parentId);
        return node;
    }
}
