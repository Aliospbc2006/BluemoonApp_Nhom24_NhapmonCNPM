package vn.bluemoon.service;

import java.math.BigDecimal;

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

    // >>> [S3-T03] bắt đầu: tổng số tiền còn nợ của hộ (chỉ khoản bắt buộc); 0 nếu không nợ
    private BigDecimal totalOutstanding;

    /** Tổng số tiền còn nợ hiện tại (chỉ khoản thu bắt buộc, theo quy tắc của {@code PaymentService}); 0 nếu không nợ. */
    public BigDecimal totalOutstanding() {
        return totalOutstanding;
    }

    HouseholdSearchRow withTotalOutstanding(BigDecimal total) {
        HouseholdSearchRow copy = new HouseholdSearchRow(household);
        copy.totalOutstanding = total;
        return copy;
    }
    // <<< [S3-T03] kết thúc
}
