package services

import (
	"fmt"
	"strconv"
	"strings"
	"time"
)

func slotWordsAr(numbers []int64) string {
	parts := make([]string, len(numbers))
	for i, n := range numbers {
		parts[i] = strconv.FormatInt(n, 10)
	}
	return strings.Join(parts, " و ")
}

func slotNounAr(count int) string {
	if count > 1 {
		return "الخانات"
	}
	return "الخانة"
}

func GreetingAr(at time.Time) string {
	switch hour := at.Hour(); {
	case hour < 12:
		return "صباح الخير"
	case hour < 16:
		return "مساء الخير"
	}
	return "طاب مساؤك"
}

func WrongPickMessageAr(picked int64, expected []int64) string {
	if len(expected) == 0 {
		return fmt.Sprintf("لقد أخذت السلاح من الخانة %d. يرجى عدم أخذ أكثر مما طلبت. أعده إلى مكانه.", picked)
	}
	return fmt.Sprintf("لقد أخذت السلاح من الخانة %d. هذا غير صحيح. يرجى الأخذ من %s %s كما اخترت.",
		picked, slotNounAr(len(expected)), slotWordsAr(expected))
}

func ApprovedMessageAr(locker string, slots []int64, door bool) string {
	text := "تمت الموافقة على طلبك."
	if door {
		text += " الباب مفتوح."
	}
	text += fmt.Sprintf(" تم فتح %s.", locker)
	if len(slots) > 0 {
		text += fmt.Sprintf(" يرجى أخذ %s %s.", slotNounAr(len(slots)), slotWordsAr(slots))
	}
	return text
}

func ReturnApprovedMessageAr(locker string) string {
	return fmt.Sprintf("تمت الموافقة. تم فتح %s. يرجى إعادة السلاح.", locker)
}

func ReturnDeclinedMessageAr() string {
	return "لم يوافق المسؤول على الإرجاع. يرجى التحدث إلى المسؤول."
}

func ReturnedMessageAr() string {
	return "شكراً لك. يرجى إغلاق باب الخزانة عند المغادرة."
}

func TakenAfterReturnMessageAr(picked int64) string {
	return fmt.Sprintf("لقد أخذت السلاح من الخانة %d. هذا ليس ضمن طلبك، وطلبك مكتمل بالفعل. يرجى إعادته.", picked)
}

func UnauthorizedTakeMessageAr(picked int64) string {
	return fmt.Sprintf("تم أخذ سلاح من الخانة %d دون طلب موافق عليه. يرجى إعادته.", picked)
}

func CloseProblemsMessageAr(problems []string) string {
	return "الاستلام غير مكتمل. " + strings.Join(problems, " ")
}

func ClosedMessageAr() string {
	return "شكراً لك. كل شيء في مكانه."
}

func MaintenanceStartMessageAr() string {
	return "يرجى إجراء أعمال الصيانة، وإغلاق الباب عند الانتهاء."
}

func MaintenanceDoneMessageAr() string {
	return "انتهت الصيانة. يرجى التأكد من إغلاق الباب."
}

func MaintenanceProblemsMessageAr(problems []string) string {
	return "الصيانة غير مكتملة. " + strings.Join(problems, " ")
}

func CorrectPickMessageAr(picked int64, last bool) string {
	text := fmt.Sprintf("الخانة %d صحيحة.", picked)
	if last {
		text += " يرجى إغلاق الخزانة وإغلاق الباب عند المغادرة."
	}
	return text
}
