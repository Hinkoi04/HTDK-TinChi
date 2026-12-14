import React, { useState, type FormEvent } from 'react';
import { CheckCircle2, Clock, RefreshCw, Search, XCircle } from 'lucide-react';
import { enrollmentService } from '../services/enrollmentService';
import type { EnrollmentStatusItem } from '../types/enrollment.types';
import '../../layout/PortalViews.css';

interface RequestHistoryViewProps {
  items: EnrollmentStatusItem[];
  onUpsertItem: (item: EnrollmentStatusItem) => void;
}

export default function RequestHistoryView({ items, onUpsertItem }: RequestHistoryViewProps) {
  const [lookupId, setLookupId] = useState('');
  const [loadingId, setLoadingId] = useState<string | null>(null);
  const [error, setError] = useState('');

  async function refreshStatus(requestId: string) {
    setLoadingId(requestId);
    setError('');
    try {
      const latest = await enrollmentService.getStatus(requestId);
      onUpsertItem(latest);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Không thể tra cứu trạng thái.');
    } finally {
      setLoadingId(null);
    }
  }

  async function handleLookup(event: FormEvent) {
    event.preventDefault();
    const trimmed = lookupId.trim();
    if (!trimmed) {
      setError('Vui lòng nhập mã yêu cầu (requestId).');
      return;
    }
    await refreshStatus(trimmed);
  }

  return (
    <div className="view-stack">
      <section className="square-card">
        <div className="card-header-row">
          <div>
            <h2 className="card-title">Tra cứu trạng thái yêu cầu</h2>
            <p className="card-subtitle">
              Theo dõi kết quả xử lý bất đồng bộ từ hàng đợi Kafka theo mã yêu cầu.
            </p>
          </div>
        </div>

        <form className="toolbar-row" onSubmit={handleLookup}>
          <div className="toolbar-field">
            <label htmlFor="lookup-request-id">Mã yêu cầu (UUID)</label>
            <input
              id="lookup-request-id"
              type="text"
              className="square-input"
              placeholder="Nhập requestId cần kiểm tra..."
              value={lookupId}
              onChange={(e) => {
                setLookupId(e.target.value);
                setError('');
              }}
            />
          </div>
          <button type="submit" className="btn-primary-square" disabled={loadingId !== null}>
            <Search size={15} />
            <span>Kiểm tra</span>
          </button>
        </form>

        {error && (
          <div className="inline-banner is-error" style={{ marginTop: 14 }} role="alert">
            <XCircle size={16} />
            <span>{error}</span>
          </div>
        )}
      </section>

      <section className="square-card">
        <div className="card-header-row">
          <h2 className="card-title">Lịch sử yêu cầu trong phiên ({items.length})</h2>
        </div>

        <div className="table-scroll">
          {items.length === 0 ? (
            <div className="empty-state">
              Chưa có yêu cầu đăng ký/hủy nào được gửi trong phiên làm việc này.
            </div>
          ) : (
            <table className="square-table">
              <thead>
                <tr>
                  <th>Mã yêu cầu</th>
                  <th>Lớp học phần</th>
                  <th>Học kỳ</th>
                  <th>Trạng thái</th>
                  <th>Chi tiết</th>
                  <th>Thao tác</th>
                </tr>
              </thead>
              <tbody>
                {items.map((item) => (
                  <tr key={item.requestId}>
                    <td style={{ fontFamily: 'monospace', fontSize: 12.5 }}>{item.requestId}</td>
                    <td>#{item.classSectionId}</td>
                    <td>{item.semesterCode}</td>
                    <td>
                      <span
                        className={`badge-square ${
                          item.status === 'SUCCESS'
                            ? 'is-success'
                            : item.status === 'FAILED'
                            ? 'is-error'
                            : 'is-pending'
                        }`}
                      >
                        {item.status === 'SUCCESS' ? (
                          <CheckCircle2 size={13} />
                        ) : item.status === 'FAILED' ? (
                          <XCircle size={13} />
                        ) : (
                          <Clock size={13} />
                        )}
                        <span>{item.status}</span>
                      </span>
                    </td>
                    <td>{item.failureReason || (item.status === 'SUCCESS' ? 'Hoàn tất' : 'Đang chờ xử lý')}</td>
                    <td>
                      <button
                        type="button"
                        className="btn-ghost-square btn-sm"
                        disabled={loadingId === item.requestId}
                        onClick={() => refreshStatus(item.requestId)}
                      >
                        <RefreshCw size={13} />
                        <span>Cập nhật</span>
                      </button>
                    </td>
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
