package com.skillshare.dto;

import lombok.Data;

@Data
public class BookingCreateDTO {

    private Long slotId;

    /** 可选：已购优惠券订单 id，核销时可联动更新订单状态 */
    private Long voucherOrderId;
}
