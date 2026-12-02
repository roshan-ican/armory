package httpserver

import (
	"errors"
	"net/http"
	"strconv"

	"armory/internal/models"
	"armory/internal/services"
)

func (s *Server) listUsers(w http.ResponseWriter, r *http.Request) {
	users, err := s.users.List(r.Context())
	if err != nil {
		serverError(w, err)
		return
	}
	page, _ := strconv.Atoi(r.URL.Query().Get("page"))
	enrollments, err := s.face.PendingPage(r.Context(), page)
	if err != nil {
		serverError(w, err)
		return
	}
	selfEntry, err := s.entry.Enabled(r.Context())
	if err != nil {
		serverError(w, err)
		return
	}
	s.render(w, "users", "layout", map[string]any{
		"Title":       "People",
		"Users":       users,
		"Enrollments": enrollments,
		"SelfEntry":   selfEntry,
	})
}

func (s *Server) setSelfEntry(w http.ResponseWriter, r *http.Request, sess services.Session) {
	err := s.entry.SetEnabled(r.Context(), sess.UserID, r.FormValue("on") == "1")
	if errors.Is(err, services.ErrNotAdmin) {
		http.Error(w, err.Error(), http.StatusForbidden)
		return
	}
	if err != nil {
		serverError(w, err)
		return
	}
	on, err := s.entry.Enabled(r.Context())
	if err != nil {
		serverError(w, err)
		return
	}
	s.render(w, "users", "self_entry", on)
}

func (s *Server) createUser(w http.ResponseWriter, r *http.Request) {
	u, err := s.users.Create(r.Context(),
		r.FormValue("name"), r.FormValue("service_no"), r.FormValue("role"))
	if errors.Is(err, services.ErrNameRequired) ||
		errors.Is(err, services.ErrInvalidRole) ||
		errors.Is(err, services.ErrUserExists) {
		formError(w, err)
		return
	}
	if err != nil {
		serverError(w, err)
		return
	}
	s.render(w, "users", "user_row", u)
}

func (s *Server) userFor(w http.ResponseWriter, r *http.Request) (models.User, bool) {
	id, err := strconv.ParseInt(r.PathValue("id"), 10, 64)
	if err != nil {
		http.NotFound(w, r)
		return models.User{}, false
	}
	u, err := s.users.Get(r.Context(), id)
	if errors.Is(err, services.ErrUserNotFound) {
		http.NotFound(w, r)
		return models.User{}, false
	}
	if err != nil {
		serverError(w, err)
		return models.User{}, false
	}
	return u, true
}

func (s *Server) requestEnrollment(w http.ResponseWriter, r *http.Request) {
	var body struct {
		Name        string      `json:"name"`
		Descriptors [][]float64 `json:"descriptors"`
	}
	if !readJSON(w, r, &body) {
		return
	}
	err := s.face.RequestEnrollment(r.Context(), body.Name, body.Descriptors)
	if errors.Is(err, services.ErrInvalidDescriptor) || errors.Is(err, services.ErrNameRequired) ||
		errors.Is(err, services.ErrEnrollmentPending) || errors.Is(err, services.ErrFaceAlreadyEnrolled) {
		http.Error(w, err.Error(), http.StatusBadRequest)
		return
	}
	if err != nil {
		serverError(w, err)
		return
	}
	s.hub.Publish()
	writeJSON(w, map[string]any{"pending": true})
}

func (s *Server) peopleBadge(w http.ResponseWriter, r *http.Request) {
	pending, err := s.face.PendingEnrollments(r.Context())
	if err != nil {
		serverError(w, err)
		return
	}
	w.Header().Set("Content-Type", "text/plain; charset=utf-8")
	if len(pending) > 0 {
		w.Write([]byte(strconv.Itoa(len(pending))))
	}
}

func (s *Server) decideEnrollment(approve bool) func(http.ResponseWriter, *http.Request, services.Session) {
	return func(w http.ResponseWriter, r *http.Request, sess services.Session) {
		id, ok := pathID(r)
		if !ok {
			http.NotFound(w, r)
			return
		}
		err := s.face.DecideEnrollment(r.Context(), id, sess.UserID, approve)
		if errors.Is(err, services.ErrEnrollmentNotFound) {
			http.NotFound(w, r)
			return
		}
		if errors.Is(err, services.ErrEnrollmentHandled) || errors.Is(err, services.ErrUserExists) {
			formErrorAt(w, err, "#enrollment-error-"+r.PathValue("id"))
			return
		}
		if err != nil {
			serverError(w, err)
			return
		}
		s.hub.Publish()
		w.Header().Set("HX-Refresh", "true")
	}
}

func (s *Server) removeUser(w http.ResponseWriter, r *http.Request) {
	id, ok := pathID(r)
	if !ok {
		http.NotFound(w, r)
		return
	}
	err := s.users.Remove(r.Context(), id)
	if errors.Is(err, services.ErrUserNotFound) {
		http.NotFound(w, r)
		return
	}
	if errors.Is(err, services.ErrUserBusy) || errors.Is(err, services.ErrCannotRemoveAdmin) {
		formErrorAt(w, err, "#person-error-"+r.PathValue("id"))
		return
	}
	if err != nil {
		serverError(w, err)
		return
	}
	s.hub.Publish()
	w.Header().Set("HX-Refresh", "true")
}

func (s *Server) renameUser(w http.ResponseWriter, r *http.Request) {
	id, ok := pathID(r)
	if !ok {
		http.NotFound(w, r)
		return
	}
	err := s.users.Rename(r.Context(), id, r.FormValue("name"))
	if errors.Is(err, services.ErrUserNotFound) {
		http.NotFound(w, r)
		return
	}
	if errors.Is(err, services.ErrNameRequired) {
		formErrorAt(w, err, "#person-error-"+r.PathValue("id"))
		return
	}
	if err != nil {
		serverError(w, err)
		return
	}
	s.hub.Publish()
	w.Header().Set("HX-Refresh", "true")
}
