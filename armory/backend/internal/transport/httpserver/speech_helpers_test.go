package httpserver_test

import (
	"testing"

	"armory/internal/live"
	"armory/internal/services"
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

func TestFaceSignInCarriesAnArabicGreeting(t *testing.T) {
	a := newApp(t, true)
	got := a.browser(t).signIn(a.user.ID)
	switch got["greeting_ar"] {
	case "صباح الخير", "مساء الخير", "طاب مساؤك":
	default:
		t.Fatalf("greeting_ar = %v", got["greeting_ar"])
	}
}

func TestBeginMaintenanceSaysItInArabicToo(t *testing.T) {
	a := newApp(t, true)
	admin := a.browser(t)
	admin.adminSignIn()
	if status, _, body := admin.do("POST", idPath("/admin/users/{id}/maintenance", a.user.ID), nil, map[string]string{"HX-Request": "true"}); status != 200 {
		t.Fatalf("assign = %d %s", status, body)
	}
	kiosk := a.browser(t)
	kiosk.signIn(a.user.ID)
	status, _, body := kiosk.do("POST", "/api/maintenance/begin", nil, nil)
	if status != 200 || asMap(t, body)["say_ar"] != services.MaintenanceStartMessageAr() {
		t.Fatalf("begin = %d %s", status, body)
	}
}
