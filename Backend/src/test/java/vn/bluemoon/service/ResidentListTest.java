package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.bluemoon.TestApp;
import vn.bluemoon.model.Household;

/** [S1-T48] Test danh sách nhân khẩu toàn hệ thống (màn hình Nhân khẩu). */
class ResidentListTest {

    private TestApp app;
    private Household household;

    @BeforeEach
    void setUp() {
        app = TestApp.create();
        app.loginAdmin();
        household = app.household("A-101");
    }

    @Test
    @DisplayName("T48: danh sách nhân khẩu toàn hệ thống lọc theo tên hoặc số căn hộ")
    void list_all_filters_by_name_or_apartment() {
        app.resident(household.id(), "Lê Thị Hoa");
        Household other = app.household("B-202");
        app.resident(other.id(), "Trần Văn Nam");
        assertEquals(2, app.ctx.residents.listAll("").size());
        assertEquals(1, app.ctx.residents.listAll("hoa").size());
        assertEquals("B-202", app.ctx.residents.listAll("b-202").get(0).apartmentNumber());
    }
}
