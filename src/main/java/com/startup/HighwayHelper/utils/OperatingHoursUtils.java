package com.startup.HighwayHelper.utils;

import java.time.Duration;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Date;
import java.util.List;

import org.springframework.util.CollectionUtils;

import com.startup.HighwayHelper.mongo.model.BusinessDBObject;
import com.startup.HighwayHelper.mongo.model.TimeSlot;

public final class OperatingHoursUtils {

	public static final ZoneId BUSINESS_ZONE = ZoneId.of(HighwayHelperConstants.BUSINESS_ZONE_ID);

	private static final int MINUTES_PER_DAY = 24 * 60;

	private OperatingHoursUtils() {
	}

	/**
	 * The customer's time in the business zone when it is within toleranceMinutes of
	 * serverNow (device clock drift, ordering right at opening/closing), otherwise
	 * serverNow. Used for orders, where the customer's clock cannot be trusted further.
	 */
	public static ZonedDateTime trustedCustomerTime(OffsetDateTime customerTime, ZonedDateTime serverNow,
			long toleranceMinutes) {
		if (customerTime == null) {
			return serverNow;
		}
		long diffSeconds = Math.abs(Duration.between(serverNow.toInstant(), customerTime.toInstant()).getSeconds());
		return diffSeconds <= toleranceMinutes * 60 ? customerTime.atZoneSameInstant(BUSINESS_ZONE) : serverNow;
	}

	public static boolean isOpenNow(BusinessDBObject business) {
		return isOpenAt(business, ZonedDateTime.now(BUSINESS_ZONE));
	}

	/**
	 * Closed if temporarily closed (until reopenAt, if set). Otherwise open when the
	 * time falls in any slot. A business without slots is treated as open.
	 */
	public static boolean isOpenAt(BusinessDBObject business, ZonedDateTime now) {
		if (isTemporarilyClosedAt(business.getTemporarilyClosed(), business.getReopenAt(), now)) {
			return false;
		}
		List<TimeSlot> slots = business.getOperatingHours();
		if (CollectionUtils.isEmpty(slots)) {
			return true;
		}
		int minute = minuteOfDay(now);
		return slots.stream().anyMatch(slot -> isWithin(slot.getOpen(), slot.getClose(), minute));
	}

	/** Minute of the day (0-1439) in the business time zone. */
	public static int minuteOfDay(ZonedDateTime now) {
		LocalTime time = now.withZoneSameInstant(BUSINESS_ZONE).toLocalTime();
		return time.getHour() * 60 + time.getMinute();
	}

	public static boolean isTemporarilyClosedAt(Boolean temporarilyClosed, Date reopenAt, ZonedDateTime now) {
		if (!Boolean.TRUE.equals(temporarilyClosed)) {
			return false;
		}
		return reopenAt == null || now.toInstant().isBefore(reopenAt.toInstant());
	}

	/** True if minute of the day falls in [open, close); handles slots past midnight. */
	public static boolean isWithin(String openHHmm, String closeHHmm, int minute) {
		int open = toMinutes(openHHmm);
		int close = toMinutes(closeHHmm);
		if (close > open) {
			return minute >= open && minute < close;
		}
		// Overnight slot, e.g. 17:00 - 02:00
		return minute >= open || minute < close;
	}

	/**
	 * Returns an error message if the slots are invalid, otherwise null. Format
	 * (HH:mm) is checked by bean validation on TimeSlot.
	 */
	public static String validateSlots(List<TimeSlot> slots) {
		if (CollectionUtils.isEmpty(slots)) {
			return "At least one operating hours slot is required";
		}
		for (TimeSlot slot : slots) {
			if (slot == null || slot.getOpen() == null || slot.getClose() == null) {
				return "open and close time are required for every slot";
			}
			if (slot.getOpen().equals(slot.getClose())) {
				return "open and close time should not be same: " + slot.getOpen();
			}
		}
		for (int i = 0; i < slots.size(); i++) {
			for (int j = i + 1; j < slots.size(); j++) {
				if (overlaps(slots.get(i), slots.get(j))) {
					return "Operating hours slots should not overlap: " + describe(slots.get(i)) + " and "
							+ describe(slots.get(j));
				}
			}
		}
		return null;
	}

	private static boolean overlaps(TimeSlot a, TimeSlot b) {
		return overlaps(a.getOpen(), a.getClose(), b.getOpen(), b.getClose());
	}

	/** True if two daily HH:mm ranges overlap; handles ranges past midnight. */
	public static boolean overlaps(String openA, String closeA, String openB, String closeB) {
		int[] ra = toRange(openA, closeA);
		int[] rb = toRange(openB, closeB);
		// Compare b on the same day and shifted a day either side to cover overnight slots
		for (int shift : new int[] { -MINUTES_PER_DAY, 0, MINUTES_PER_DAY }) {
			if (ra[0] < rb[1] + shift && rb[0] + shift < ra[1]) {
				return true;
			}
		}
		return false;
	}

	private static int[] toRange(String openHHmm, String closeHHmm) {
		int open = toMinutes(openHHmm);
		int close = toMinutes(closeHHmm);
		if (close <= open) {
			close += MINUTES_PER_DAY;
		}
		return new int[] { open, close };
	}

	public static int toMinutes(String hhmm) {
		LocalTime time = LocalTime.parse(hhmm);
		return time.getHour() * 60 + time.getMinute();
	}

	private static String describe(TimeSlot slot) {
		return slot.getOpen() + "-" + slot.getClose();
	}
}
