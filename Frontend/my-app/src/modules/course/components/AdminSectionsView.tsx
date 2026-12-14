import React, { useState, type FormEvent } from 'react';
import { AlertCircle, CheckCircle2, Plus, Save } from 'lucide-react';
import { courseService } from '../services/courseService';
import '../../layout/PortalViews.css';

export default function AdminSectionsView() {
  const [subjectCode, setSubjectCode] = useState('');
  const [semesterCode, setSemesterCode] = useState('');
  const [lecturerId, setLecturerId] = useState('');
  const [room, setRoom] = useState('');
  const [maxSeats, setMaxSeats] = useState('60');
  const [dayOfWeek, setDayOfWeek] = useState('2');
  const [startPeriod, setStartPeriod] = useState('1');
  const [endPeriod, setEndPeriod] = useState('3');
  const [createReason, setCreateReason] = useState('');

  const [editSectionId, setEditSectionId] = useState('');
  const [editMaxSeats, setEditMaxSeats] = useState('');
  const [editReason, setEditReason] = useState('');

  const [submitting, setSubmitting] = useState(false);
  const [feedback, setFeedback] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  async function handleCreateSection(event: FormEvent) {
    event.preventDefault();
    setSubmitting(true);
    setFeedback(null);
    try {
      const created = await courseService.createSection({
        subjectCode: subjectCode.trim(),
        semesterCode: semesterCode.trim(),
        lecturerId: lecturerId.trim(),
        room: room.trim() || undefined,
        maxSeats: Number(maxSeats),
        schedules: [
          {
            dayOfWeek: Number(dayOfWeek),
            startPeriod: Number(startPeriod),
            endPeriod: Number(endPeriod),
          },
        ],
        reason: createReason.trim(),
      });
      setFeedback({
        type: 'success',
        text: `Đã tạo lớp #${created.id} (${created.subjectCode}) thành công và ghi Outbox/Audit.`,
      });
      setCreateReason('');
    } catch (err) {
      setFeedback({
        type: 'error',
        text: err instanceof Error ? err.message : 'Không thể tạo lớp học phần.',
      });
    } finally {
      setSubmitting(false);
    }
  }

  async function handleUpdateSeats(event: FormEvent) {
    event.preventDefault();
    setSubmitting(true);
    setFeedback(null);
    try {
      const updated = await courseService.updateMaxSeats(Number(editSectionId), {
        maxSeats: Number(editMaxSeats),
        reason: editReason.trim(),
      });
      setFeedback({
        type: 'success',
        text: `Đã cập nhật lớp #${updated.id}: sĩ số mới = ${updated.maxSeats}, version = ${updated.version}.`,
      });
      setEditReason('');
    } catch (err) {
      setFeedback({
        type: 'error',
        text: err instanceof Error ? err.message : 'Không thể cập nhật sĩ số.',
      });
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="view-stack">
      {feedback && (
        <div
          className={`inline-banner ${feedback.type === 'success' ? 'is-success' : 'is-error'}`}
          role="alert"
        >
          {feedback.type === 'success' ? <CheckCircle2 size={16} /> : <AlertCircle size={16} />}
          <span>{feedback.text}</span>
        </div>
      )}

      <section className="square-card">
        <div className="card-header-row">
          <div>
            <h2 className="card-title">Tạo lớp học phần mới (Admin)</h2>
            <p className="card-subtitle">
              Ghi nhận Audit DIRECT và đẩy sự kiện đồng bộ sang enrollment-service.
            </p>
          </div>
        </div>

        <form className="form-stack" onSubmit={handleCreateSection}>
          <div className="toolbar-row">
            <div className="toolbar-field">
              <label htmlFor="admin-subject-code">Mã môn học</label>
              <input
                id="admin-subject-code"
                className="square-input"
                value={subjectCode}
                onChange={(e) => setSubjectCode(e.target.value)}
                placeholder="VD: CS101"
                required
              />
            </div>
            <div className="toolbar-field">
              <label htmlFor="admin-semester-code">Mã học kỳ</label>
              <input
                id="admin-semester-code"
                className="square-input"
                value={semesterCode}
                onChange={(e) => setSemesterCode(e.target.value)}
                placeholder="VD: 2026_HK1"
                required
              />
            </div>
            <div className="toolbar-field">
              <label htmlFor="admin-lecturer">Mã giảng viên</label>
              <input
                id="admin-lecturer"
                className="square-input"
                value={lecturerId}
                onChange={(e) => setLecturerId(e.target.value)}
                placeholder="VD: GV001"
                required
              />
            </div>
          </div>

          <div className="toolbar-row">
            <div className="toolbar-field">
              <label htmlFor="admin-room">Phòng học</label>
              <input
                id="admin-room"
                className="square-input"
                value={room}
                onChange={(e) => setRoom(e.target.value)}
                placeholder="VD: A101"
              />
            </div>
            <div className="toolbar-field">
              <label htmlFor="admin-max-seats">Sĩ số tối đa</label>
              <input
                id="admin-max-seats"
                type="number"
                min={1}
                className="square-input"
                value={maxSeats}
                onChange={(e) => setMaxSeats(e.target.value)}
                required
              />
            </div>
            <div className="toolbar-field">
              <label htmlFor="admin-day">Thứ (2..8)</label>
              <input
                id="admin-day"
                type="number"
                min={2}
                max={8}
                className="square-input"
                value={dayOfWeek}
                onChange={(e) => setDayOfWeek(e.target.value)}
                required
              />
            </div>
            <div className="toolbar-field">
              <label htmlFor="admin-start">Tiết bắt đầu</label>
              <input
                id="admin-start"
                type="number"
                min={1}
                className="square-input"
                value={startPeriod}
                onChange={(e) => setStartPeriod(e.target.value)}
                required
              />
            </div>
            <div className="toolbar-field">
              <label htmlFor="admin-end">Tiết kết thúc</label>
              <input
                id="admin-end"
                type="number"
                min={1}
                className="square-input"
                value={endPeriod}
                onChange={(e) => setEndPeriod(e.target.value)}
                required
              />
            </div>
          </div>

          <div className="toolbar-row">
            <div className="toolbar-field">
              <label htmlFor="admin-create-reason">Lý do thao tác (bắt buộc)</label>
              <input
                id="admin-create-reason"
                className="square-input"
                value={createReason}
                onChange={(e) => setCreateReason(e.target.value)}
                placeholder="Nhập lý do mở lớp học phần..."
                required
              />
            </div>
            <button type="submit" className="btn-primary-square" disabled={submitting}>
              <Plus size={15} />
              <span>Tạo lớp học phần</span>
            </button>
          </div>
        </form>
      </section>

      <section className="square-card">
        <div className="card-header-row">
          <div>
            <h2 className="card-title">Điều chỉnh sĩ số lớp học phần</h2>
            <p className="card-subtitle">
              Tự động tăng version + 1 và đồng bộ lại số ghế khả dụng.
            </p>
          </div>
        </div>

        <form className="toolbar-row" onSubmit={handleUpdateSeats}>
          <div className="toolbar-field">
            <label htmlFor="edit-section-id">ID lớp học phần</label>
            <input
              id="edit-section-id"
              type="number"
              min={1}
              className="square-input"
              value={editSectionId}
              onChange={(e) => setEditSectionId(e.target.value)}
              placeholder="VD: 10"
              required
            />
          </div>
          <div className="toolbar-field">
            <label htmlFor="edit-max-seats">Sĩ số mới</label>
            <input
              id="edit-max-seats"
              type="number"
              min={1}
              className="square-input"
              value={editMaxSeats}
              onChange={(e) => setEditMaxSeats(e.target.value)}
              placeholder="VD: 80"
              required
            />
          </div>
          <div className="toolbar-field">
            <label htmlFor="edit-reason">Lý do điều chỉnh</label>
            <input
              id="edit-reason"
              className="square-input"
              value={editReason}
              onChange={(e) => setEditReason(e.target.value)}
              placeholder="VD: Tăng chỉ tiêu theo nhu cầu"
              required
            />
          </div>
          <button type="submit" className="btn-primary-square" disabled={submitting}>
            <Save size={15} />
            <span>Cập nhật sĩ số</span>
          </button>
        </form>
      </section>
    </div>
  );
}
