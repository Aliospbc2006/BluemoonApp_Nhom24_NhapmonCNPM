package vn.bluemoon.service;


import vn.bluemoon.model.Household;

/**
 * [S3-T01][S3-T03] Một dòng kết quả tìm hộ: hộ gia đình kèm tổng số tiền còn nợ. Bất biến đối với bên ngoài: chỉ
 * {@link HouseholdSearchService} tạo dòng; {@link #withTotalOutstanding} trả về bản sao có số nợ.
 */
public final class HouseholdSearchRow {

    // >>> [S3-T01] bắt đầu: hộ gia đình của dòng kết quả
    private final Household household;

    HouseholdSearchRow(Household household) {
        this.household = household;
    }

    public Household household() {
        return household;
    }

    public long id() {
        return household.id();
    }

    public String apartmentNumber() {
        return household.apartmentNumber();
    }

    public String ownerName() {
        return household.ownerName();
    }
    // <<< [S3-T01] kết thúc

}
