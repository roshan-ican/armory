package services

import (
	"context"
	"reflect"
	"strings"
	"testing"
)

func TestWrongPickBlamesApprovedRequesterNotEarlierCollected(t *testing.T) {
	ctx := context.Background()
	f := newFlow(t)

	first, err := f.svc.CreateForLocker(ctx, f.user.ID, f.locker.ID, []int64{1}, "")
	if err != nil {
		t.Fatal(err)
	}
	if _, err := f.svc.Approve(ctx, f.admin.ID, first.ID); err != nil {
		t.Fatal(err)
	}
	f.sensor(t, 1, 0)

	second, err := f.svc.CreateForLocker(ctx, f.other.ID, f.locker.ID, []int64{2}, "")
	if err != nil {
		t.Fatal(err)
	}
	if _, err := f.svc.Approve(ctx, f.admin.ID, second.ID); err != nil {
		t.Fatal(err)
	}

	alerts, cancel := f.hub.SubscribeAlerts()
	defer cancel()

	f.sensor(t, 3, 0)

	vFirst, err := f.svc.View(ctx, f.user.ID, first.ID)
	if err != nil {
		t.Fatal(err)
	}
	if len(vFirst.Wrong) != 0 {
		t.Fatalf("earlier collected request was blamed: wrong = %v, want none", vFirst.Wrong)
	}

	vSecond, err := f.svc.View(ctx, f.other.ID, second.ID)
	if err != nil {
		t.Fatal(err)
	}
	if !reflect.DeepEqual(vSecond.Wrong, []int64{3}) {
		t.Fatalf("approved request wrong = %v, want [3]", vSecond.Wrong)
	}

	select {
	case a := <-alerts:
		if !strings.Contains(a.Text, f.other.Name) {
			t.Fatalf("alert blamed the wrong person: %q, want %q", a.Text, f.other.Name)
		}
	default:
		t.Fatal("expected an admin alert")
	}
}

func TestWrongGunAlarmStaysOnWhenAnotherRequesterUsesSameLocker(t *testing.T) {
	ctx := context.Background()
	f := newFlow(t)

	first, err := f.svc.CreateForLocker(ctx, f.user.ID, f.locker.ID, []int64{1}, "")
	if err != nil {
		t.Fatal(err)
	}
	if _, err := f.svc.Approve(ctx, f.admin.ID, first.ID); err != nil {
		t.Fatal(err)
	}
	f.sensor(t, 1, 0)
	f.sensor(t, 3, 0)
	if !f.alarmOn() {
		t.Fatalf("alarm should be on after wrong gun, alarms = %v", f.hw.alarms)
	}

	second, err := f.svc.CreateForLocker(ctx, f.other.ID, f.locker.ID, []int64{2}, "")
	if err != nil {
		t.Fatal(err)
	}
	if _, err := f.svc.Approve(ctx, f.admin.ID, second.ID); err != nil {
		t.Fatal(err)
	}
	f.sensor(t, 2, 0)
	if !f.alarmOn() {
		t.Fatalf("alarm was silenced while slot 3 is still missing, alarms = %v", f.hw.alarms)
	}

	f.sensor(t, 3, 1)
	if f.alarmOn() {
		t.Fatalf("alarm should clear once slot 3 is returned, alarms = %v", f.hw.alarms)
	}
}
