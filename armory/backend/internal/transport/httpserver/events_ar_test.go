package httpserver

import (
	"net/http"
	"net/http/httptest"
	"testing"

	"armory/internal/live"
)

func TestEventsSendsArabicAfterEnglish(t *testing.T) {
	hub := live.NewHub()
	srv := &Server{hub: hub}
	ts := httptest.NewServer(http.HandlerFunc(srv.events))
	t.Cleanup(ts.Close)

	kiosk := openStream(t, ts.URL+"?speech=1")
	if !waitFor(kiosk, ": connected") {
		t.Fatal("stream did not open")
	}
	hub.Speak(live.Speech{En: "Slot 1 is correct.", Ar: "الخانة 1\nصحيحة."})
	for _, want := range []string{"event: say", "data: Slot 1 is correct.", "event: say-ar", "data: الخانة 1 صحيحة."} {
		if !waitFor(kiosk, want) {
			t.Fatalf("missing %q", want)
		}
	}
}

func TestEventsArabicFallsBackToEnglish(t *testing.T) {
	hub := live.NewHub()
	srv := &Server{hub: hub}
	ts := httptest.NewServer(http.HandlerFunc(srv.events))
	t.Cleanup(ts.Close)

	kiosk := openStream(t, ts.URL+"?speech=1")
	if !waitFor(kiosk, ": connected") {
		t.Fatal("stream did not open")
	}
	hub.Say("hello")
	for _, want := range []string{"event: say", "data: hello", "event: say-ar", "data: hello"} {
		if !waitFor(kiosk, want) {
			t.Fatalf("missing %q", want)
		}
	}
}
