package services

import (
	"context"
	"testing"
	"time"

	"armory/internal/live"
	"armory/internal/models"
)

func englishSpeech(h *live.Hub) (<-chan string, func()) {
	src, cancel := h.SubscribeSpeech()
	out := make(chan string, 4)
	go func() {
		for line := range src {
			out <- line.En
		}
	}()
	return out, cancel
}

func TestArabicMessages(t *testing.T) {
	cases := []struct{ got, want string }{
		{ApprovedMessageAr("East", []int64{1}, true), "تمت الموافقة على طلبك. الباب مفتوح. تم فتح East. يرجى أخذ الخانة 1."},
		{ApprovedMessageAr("East", []int64{1, 2, 3}, false), "تمت الموافقة على طلبك. تم فتح East. يرجى أخذ الخانات 1 و 2 و 3."},
		{ApprovedMessageAr("East", nil, false), "تمت الموافقة على طلبك. تم فتح East."},
		{WrongPickMessageAr(3, []int64{1}), "لقد أخذت السلاح من الخانة 3. هذا غير صحيح. يرجى الأخذ من الخانة 1 كما اخترت."},
		{WrongPickMessageAr(3, []int64{1, 2}), "لقد أخذت السلاح من الخانة 3. هذا غير صحيح. يرجى الأخذ من الخانات 1 و 2 كما اخترت."},
		{WrongPickMessageAr(3, nil), "لقد أخذت السلاح من الخانة 3. يرجى عدم أخذ أكثر مما طلبت. أعده إلى مكانه."},
		{CorrectPickMessageAr(2, false), "الخانة 2 صحيحة."},
		{CorrectPickMessageAr(2, true), "الخانة 2 صحيحة. يرجى إغلاق الخزانة وإغلاق الباب عند المغادرة."},
		{ReturnApprovedMessageAr("East"), "تمت الموافقة. تم فتح East. يرجى إعادة السلاح."},
		{CloseProblemsMessageAr([]string{"أ.", "ب."}), "الاستلام غير مكتمل. أ. ب."},
	}
	for i, c := range cases {
		if c.got != c.want {
			t.Errorf("case %d: got %q, want %q", i, c.got, c.want)
		}
	}
}

func TestGreetingArFollowsTheHour(t *testing.T) {
	for hour, want := range map[int]string{0: "صباح الخير", 11: "صباح الخير", 12: "مساء الخير", 15: "مساء الخير", 16: "طاب مساؤك", 23: "طاب مساؤك"} {
		if got := GreetingAr(time.Date(2026, 11, 27, hour, 59, 0, 0, time.UTC)); got != want {
			t.Errorf("%d:59 = %q, want %q", hour, got, want)
		}
	}
}

func TestVerifyReturnArMatchesEnglishProblemForProblem(t *testing.T) {
	req := models.Request{Slots: []models.RequestSlot{{SlotNo: 1}, {SlotNo: 2}, {SlotNo: 3}}}
	slots := []models.Slot{{SlotNo: 1, Reading: 1}, {SlotNo: 2, Reading: 2}, {SlotNo: 3, Reading: 0}}
	en := VerifyReturn(req, slots, []int64{4})
	ar := VerifyReturnAr(req, slots, []int64{4})
	want := []string{"الخانة 2 لا تستشعر.", "الخانة 3 فارغة، السلاح لم يُعَد.", "الخانة 4 فارغة، تم أخذ سلاح غير مخصص."}
	if len(en) != 3 || len(ar) != len(want) {
		t.Fatalf("en %v, ar %v", en, ar)
	}
	for i := range want {
		if ar[i] != want[i] {
			t.Errorf("ar[%d] = %q, want %q", i, ar[i], want[i])
		}
	}
}

func TestApproveSpeaksBothLanguages(t *testing.T) {
	ctx := context.Background()
	f := newFlow(t)
	spoken, cancel := f.hub.SubscribeSpeech()
	defer cancel()
	req, err := f.svc.Create(ctx, f.user.ID, "rifle", "")
	if err != nil {
		t.Fatal(err)
	}
	if _, err := f.svc.Approve(ctx, f.admin.ID, req.ID); err != nil {
		t.Fatal(err)
	}
	select {
	case line := <-spoken:
		if line.En != ApprovedMessage("East", []int64{1}, true) || line.Ar != ApprovedMessageAr("East", []int64{1}, true) {
			t.Fatalf("got %+v", line)
		}
	case <-time.After(time.Second):
		t.Fatal("approval spoke nothing")
	}
}
