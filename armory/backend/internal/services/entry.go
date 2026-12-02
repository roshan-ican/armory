package services

import (
	"context"
	"log"

	"armory/internal/database"
	"armory/internal/live"
	"armory/internal/models"
)

type EntryService struct {
	store *database.Store
	hw    Hardware
	hub   *live.Hub
}

func NewEntryService(store *database.Store, hw Hardware, hub *live.Hub) *EntryService {
	return &EntryService{store: store, hw: hw, hub: hub}
}

func (s *EntryService) Enabled(ctx context.Context) (bool, error) {
	return s.store.SelfEntryEnabled(ctx)
}

func (s *EntryService) SetEnabled(ctx context.Context, adminID int64, on bool) error {
	if err := requireAdmin(ctx, s.store, adminID); err != nil {
		return err
	}
	if err := s.store.SetSelfEntry(ctx, on); err != nil {
		return err
	}
	log.Printf("admin %d: self entry on = %v", adminID, on)
	s.hub.Publish()
	return nil
}

func (s *EntryService) Enter(ctx context.Context, u models.User) (bool, error) {
	if u.IsAdmin() {
		return false, nil
	}
	on, err := s.store.SelfEntryEnabled(ctx)
	if err != nil || !on {
		return false, err
	}
	if err := s.hw.OpenDoor(ctx); err != nil {
		log.Printf("self entry %d: open door: %v", u.ID, err)
	}
	if err := s.store.LogSelfEntry(ctx, u.ID); err != nil {
		return true, err
	}
	log.Printf("self entry: %s (%d) opened the door", u.Name, u.ID)
	s.hub.Publish()
	return true, nil
}
