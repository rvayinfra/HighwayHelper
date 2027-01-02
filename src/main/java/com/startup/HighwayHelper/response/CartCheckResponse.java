package com.startup.HighwayHelper.response;

import java.util.Date;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonRootName;
import com.startup.HighwayHelper.utils.CartCheckUtils.CartIssue;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * validateCart and confirmOrder: whether the cart or order can go ahead, and each item that
 * changed (unavailable, not served on arrival, price changed) so the app can update the cart.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonRootName("CartCheckResponse")
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CartCheckResponse {

	private String code;

	private String message;

	private boolean canOrder;

	private String orderId;

	private List<CartIssue> issues;

	private Date expectedArrivalTime;

	private Long travelMinutes;
}
