package services

import (
	"fmt"
	"slices"

	"armory/internal/models"
)

func VerifyReturn(req models.Request, slots []models.Slot, wrong []int64) []string {
	en, _ := verifyReturn(req, slots, wrong)
	return en
}

func VerifyReturnAr(req models.Request, slots []models.Slot, wrong []int64) []string {
	_, ar := verifyReturn(req, slots, wrong)
	return ar
}

func verifyReturn(req models.Request, slots []models.Slot, wrong []int64) (en, ar []string) {
	reading := make(map[int64]int64, len(slots))
	for _, sl := range slots {
		reading[sl.SlotNo] = sl.Reading
	}

	for _, rs := range req.Slots {
		switch reading[rs.SlotNo] {
		case 1:
		case 2:
			en = append(en, fmt.Sprintf("Slot %d is not detecting.", rs.SlotNo))
			ar = append(ar, fmt.Sprintf("الخانة %d لا تستشعر.", rs.SlotNo))
		default:
			en = append(en, fmt.Sprintf("Slot %d is empty, the gun is not back.", rs.SlotNo))
			ar = append(ar, fmt.Sprintf("الخانة %d فارغة، السلاح لم يُعَد.", rs.SlotNo))
		}
	}
	for _, no := range wrong {
		if slices.ContainsFunc(req.Slots, func(rs models.RequestSlot) bool { return rs.SlotNo == no }) {
			continue
		}
		en = append(en, fmt.Sprintf("Slot %d is empty, a gun was taken that was not assigned.", no))
		ar = append(ar, fmt.Sprintf("الخانة %d فارغة، تم أخذ سلاح غير مخصص.", no))
	}
	return en, ar
}
