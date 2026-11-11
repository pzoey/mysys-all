package org.dromara.odm.ltc;

import org.dromara.odm.ltc.OdmLtcObjectMap.ObjectLink;
import org.dromara.odm.util.OdmFollowMatrix;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OdmLtcObjectMapTest {

    @Test
    void stagesMatchExistingColumns() {
        assertEquals("需求沟通", OdmLtcObjectMap.stageLabel("1"));
        assertEquals("方案", OdmLtcObjectMap.stageLabel("2"));
        assertEquals("打样", OdmLtcObjectMap.stageLabel("3"));
        assertEquals("报价", OdmLtcObjectMap.stageLabel("4"));
        assertEquals("下单", OdmLtcObjectMap.stageLabel("5"));
        assertEquals("生产", OdmLtcObjectMap.stageLabel("6"));
        assertEquals("完结", OdmLtcObjectMap.stageLabel("7"));
        assertEquals(7, OdmLtcObjectMap.stages().size());
    }

    @Test
    void normalFollowTypesFollowTheMatrix() {
        assertEquals(List.of(), OdmLtcObjectMap.normalFollowTypes("1"));
        assertEquals(List.of(OdmFollowMatrix.TYPE_DESIGN), OdmLtcObjectMap.normalFollowTypes("2"));
        assertEquals(List.of(OdmFollowMatrix.TYPE_SAMPLE), OdmLtcObjectMap.normalFollowTypes("3"));
        assertEquals(List.of(OdmFollowMatrix.TYPE_QUOTE), OdmLtcObjectMap.normalFollowTypes("4"));
        assertEquals(List.of(OdmFollowMatrix.TYPE_ORDER), OdmLtcObjectMap.normalFollowTypes("5"));
        assertEquals(List.of(), OdmLtcObjectMap.normalFollowTypes("6"));
        assertEquals(List.of(), OdmLtcObjectMap.normalFollowTypes("7"));
        assertTrue(OdmLtcObjectMap.pausedOrTerminated("3"));
        assertTrue(OdmLtcObjectMap.pausedOrTerminated("5"));
    }

    @Test
    void objectChainCoversEightBusinessObjects() {
        assertEquals(8, OdmLtcObjectMap.OBJECTS.size());
        ObjectLink project = OdmLtcObjectMap.objectOf("project");
        ObjectLink follow = OdmLtcObjectMap.objectOf("follow");
        assertEquals("odm_project", project.table);
        assertEquals("project_id", project.idColumn);
        assertEquals("/odm/project-detail/:projectId", project.detailPath);
        assertEquals("odm:project:query", project.queryPerm);
        assertEquals(OdmLtcObjectMap.FOLLOW_FORM_PATH, follow.detailPath);
        assertEquals("odm_task_follow", follow.table);
        assertTrue(follow.parents.contains("salesProduct"));
        assertTrue(follow.parents.contains("orderDemand"));
        assertNull(OdmLtcObjectMap.objectOf("country").detailPath);
        assertEquals("翻单", OdmLtcObjectMap.taskTypeLabel("3"));
        assertEquals("已取消", OdmLtcObjectMap.execStatusLabel("6"));
    }
}
