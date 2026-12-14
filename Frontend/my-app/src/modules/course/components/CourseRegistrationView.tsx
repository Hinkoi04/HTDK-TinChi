import React, { useCallback, useEffect, useState } from 'react';
import {
  AlertCircle,
  BookOpen,
  Calendar,
  CheckCircle2,
  Plus,
  RefreshCw,
  Search,
  Trash2,
} from 'lucide-react';
import { courseService } from '../services/courseService';
import type { ClassSectionItem, SemesterItem } from '../types/course.types';
import { enrollmentService } from '../../enrollment/services/enrollmentService';
import type { EnrollmentStatusItem } from '../../enrollment/types/enrollment.types';
import '../../layout/PortalViews.css';

interface CourseRegistrationViewProps {
  isStudent: boolean;
  onTrackRequest: (item: EnrollmentStatusItem) => void;
}

const DAY_LABELS: Record<number, string> = {
  2: 'Thứ 2',
  3: 'Thứ 3',
  4: 'Thứ 4',
  5: 'Thứ 5',
  6: 'Thứ 6',
  7: 'Thứ 7',
  8: 'Chủ nhật',
};

export default function CourseRegistrationView({
  isStudent,
  onTrackRequest,
}: CourseRegistrationViewProps) {
  const [semesters, setSemesters] = useState<SemesterItem[]>([]);
  const [selectedSemester, setSelectedSemester] = useState('');
  const [subjectFilter, setSubjectFilter] = useState('');
  const [sections, setSections] = useState<ClassSectionItem[]>([]);
  const [loadingSemesters, setLoadingSemesters] = useState(true);
  const [loadingSections, setLoadingSections] = useState(false);
  const [submittingId, setSubmittingId] = useState<number | null>(null);
  const [banner, setBanner] = useState<{ type: 'success' | 'error' | 'info'; text: string } | null>(null);

  const loadSemesters = useCallback(async () => {
    setLoadingSemesters(true);
    setBanner(null);
    try {
      const openList = await courseService.getOpenSemesters();
      const list = openList.length > 0 ? openList : await courseService.getAllSemesters();
      setSemesters(list);
      if (list.length > 0) {
        setSelectedSemester((prev) => prev || list[0].semesterCode);
      }
    } catch (err) {
      setBanner({
        type: 'error',
        text: err instanceof Error ? err.message : 'Không thể tải danh sách học kỳ.',
      });
    } finally {
      setLoadingSemesters(false);
    }
  }, []);

  const loadSections = useCallback(async (semesterCode: string, subjectCode?: string) => {
    if (!semesterCode) {
      setSections([]);
      return;
    }
    setLoadingSections(true);
    try {
      const data = await courseService.getSections(semesterCode, subjectCode);
      setSections(data);
    } catch (err) {
      setBanner({
        type: 'error',
        text: err instanceof Error ? err.message : 'Không thể tải danh sách lớp học phần.',
      });
    } finally {
      setLoadingSections(false);
    }
  }, []);

  useEffect(() => {
    loadSemesters();
  }, [loadSemesters]);

  useEffect(() => {
    if (selectedSemester) {
      loadSections(selectedSemester, subjectFilter);
    }
  }, [selectedSemester, loadSections, subjectFilter]);

  async function pollFinalStatus(requestId: string, initialItem: EnrollmentStatusItem) {
    onTrackRequest(initialItem);
    for (let attempt = 0; attempt < 8; attempt++) {
      await new Promise((resolve) => setTimeout(resolve, 1000));
      try {
        const latest = await enrollmentService.getStatus(requestId);
        onTrackRequest(latest);
        if (latest.status === 'SUCCESS') {
          setBanner({
            type: 'success',
            text: `Yêu cầu #${requestId.slice(0, 8)} đã xử lý thành công.`,
          });
          return;
        }
        if (latest.status === 'FAILED') {
          setBanner({
            type: 'error',
            text: latest.failureReason || `Yêu cầu thất bại (${latest.failureCode || 'FAILED'}).`,
          });
          return;
        }
      } catch {
        // Tiếp tục kiểm tra ở lần kế tiếp nếu mạng tạm gián đoạn
      }
    }
  }

  async function handleAction(section: ClassSectionItem, action: 'ENROLL' | 'CANCEL') {
    setSubmittingId(section.id);
    setBanner(null);
    try {
      const accepted =
        action === 'ENROLL'
          ? await enrollmentService.enroll(section.id, section.semesterCode)
          : await enrollmentService.cancel(section.id, section.semesterCode, 'Sinh viên tự hủy');

      setBanner({
        type: 'info',
        text: `Đã gửi yêu cầu ${action === 'ENROLL' ? 'đăng ký' : 'hủy'} lớp ${section.subjectCode} (Mã: ${accepted.requestId.slice(0, 8)}...).`,
      });

      const pendingItem: EnrollmentStatusItem = {
        requestId: accepted.requestId,
        studentId: accepted.studentId,
        classSectionId: accepted.classSectionId,
        semesterCode: accepted.semesterCode,
        status: accepted.status,
        failureCode: null,
        failureReason: null,
        updatedAt: accepted.acceptedAt,
      };
      void pollFinalStatus(accepted.requestId, pendingItem);
    } catch (err) {
      setBanner({
        type: 'error',
        text: err instanceof Error ? err.message : 'Không thể gửi yêu cầu.',
      });
    } finally {
      setSubmittingId(null);
    }
  }

  return (
    <div className="view-stack">
      <section className="square-card">
        <div className="card-header-row">
          <div>
            <h2 className="card-title">Tra cứu & Đăng ký lớp học phần</h2>
            <p className="card-subtitle">
              Chọn học kỳ và lọc theo mã môn học để xem lịch học và đăng ký trực tuyến.
            </p>
          </div>
          <button
            type="button"
            className="btn-ghost-square btn-sm"
            onClick={() => loadSections(selectedSemester, subjectFilter)}
            disabled={loadingSections || !selectedSemester}
          >
            <RefreshCw size={14} />
            <span>Làm mới</span>
          </button>
        </div>

        <div className="toolbar-row">
          <div className="toolbar-field">
            <label htmlFor="semester-select">Học kỳ</label>
            <select
              id="semester-select"
              className="square-select"
              value={selectedSemester}
              disabled={loadingSemesters || semesters.length === 0}
              onChange={(e) => setSelectedSemester(e.target.value)}
            >
              {semesters.length === 0 && <option value="">Không có học kỳ</option>}
              {semesters.map((sem) => (
                <option key={sem.semesterCode} value={sem.semesterCode}>
                  {sem.semesterName} ({sem.semesterCode}){sem.registrationOpen ? ' · Đang mở' : ''}
                </option>
              ))}
            </select>
          </div>

          <div className="toolbar-field">
            <label htmlFor="subject-filter">Mã môn học (tùy chọn)</label>
            <input
              id="subject-filter"
              type="text"
              className="square-input"
              placeholder="Ví dụ: CS101"
              value={subjectFilter}
              onChange={(e) => setSubjectFilter(e.target.value)}
            />
          </div>

          <button
            type="button"
            className="btn-primary-square"
            onClick={() => loadSections(selectedSemester, subjectFilter)}
            disabled={loadingSections || !selectedSemester}
          >
            <Search size={15} />
            <span>Tìm kiếm</span>
          </button>
        </div>
      </section>

      {banner && (
        <div
          className={`inline-banner ${
            banner.type === 'success' ? 'is-success' : banner.type === 'error' ? 'is-error' : 'is-info'
          }`}
          role="status"
        >
          {banner.type === 'success' ? (
            <CheckCircle2 size={16} />
          ) : banner.type === 'error' ? (
            <AlertCircle size={16} />
          ) : (
            <BookOpen size={16} />
          )}
          <span>{banner.text}</span>
        </div>
      )}

      <section className="square-card">
        <div className="table-scroll">
          {loadingSections ? (
            <div className="empty-state">Đang tải danh sách lớp học phần...</div>
          ) : sections.length === 0 ? (
            <div className="empty-state">
              Chưa có lớp học phần nào cho bộ lọc hiện tại.
            </div>
          ) : (
            <table className="square-table">
              <thead>
                <tr>
                  <th>Mã lớp</th>
                  <th>Môn học</th>
                  <th>Tín chỉ</th>
                  <th>Giảng viên / Phòng</th>
                  <th>Lịch học</th>
                  <th>Sĩ số tối đa</th>
                  {isStudent && <th>Thao tác</th>}
                </tr>
              </thead>
              <tbody>
                {sections.map((sec) => (
                  <tr key={sec.id}>
                    <td>
                      <strong>#{sec.id}</strong>
                    </td>
                    <td>
                      <div>
                        <strong>{sec.subjectCode}</strong>
                      </div>
                      <div style={{ fontSize: '12.5px', color: '#6b7280' }}>{sec.subjectName}</div>
                    </td>
                    <td>{sec.credits}</td>
                    <td>
                      <div>{sec.lecturerId}</div>
                      <div style={{ fontSize: '12px', color: '#6b7280' }}>
                        {sec.room || 'Chưa xếp phòng'}
                      </div>
                    </td>
                    <td>
                      <div className="schedule-list">
                        {sec.schedules.length === 0 ? (
                          <span>Chưa có lịch</span>
                        ) : (
                          sec.schedules.map((slot, idx) => (
                            <span key={idx} style={{ display: 'inline-flex', alignItems: 'center', gap: 5 }}>
                              <Calendar size={12} />
                              {DAY_LABELS[slot.dayOfWeek] || `Thứ ${slot.dayOfWeek}`}: Tiết {slot.startPeriod}–{slot.endPeriod}
                            </span>
                          ))
                        )}
                      </div>
                    </td>
                    <td>{sec.maxSeats}</td>
                    {isStudent && (
                      <td>
                        <div className="actions-cell">
                          <button
                            type="button"
                            className="btn-primary-square btn-sm"
                            disabled={submittingId === sec.id}
                            onClick={() => handleAction(sec, 'ENROLL')}
                          >
                            <Plus size={14} />
                            <span>Đăng ký</span>
                          </button>
                          <button
                            type="button"
                            className="btn-danger-square btn-sm"
                            disabled={submittingId === sec.id}
                            onClick={() => handleAction(sec, 'CANCEL')}
                          >
                            <Trash2 size={14} />
                            <span>Hủy</span>
                          </button>
                        </div>
                      </td>
                    )}
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      </section>
    </div>
  );
}
