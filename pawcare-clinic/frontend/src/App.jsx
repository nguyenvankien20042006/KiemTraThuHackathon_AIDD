import { useEffect, useState } from "react";
import {
  cancelStay,
  completeStay,
  createStay,
  fetchDailyReport,
  fetchHealth,
  fetchRescheduleHistory,
  fetchStays,
  rescheduleStay,
} from "./api";

const INITIAL_FORM = {
  petName: "",
  ownerName: "",
  kennelType: "SMALL",
  checkInDate: "2026-12-24",
  nights: 2,
};

function formatVnd(amount) {
  if (amount === null || amount === undefined) {
    return "-";
  }
  return `${Number(amount).toLocaleString("vi-VN")} VND`;
}

export default function App() {
  const [today, setToday] = useState("...");
  const [stays, setStays] = useState([]);
  const [loadingStays, setLoadingStays] = useState(false);
  const [form, setForm] = useState(INITIAL_FORM);
  const [statusFilter, setStatusFilter] = useState("");
  const [petNameFilter, setPetNameFilter] = useState("");
  const [reportDate, setReportDate] = useState("2026-12-26");
  const [report, setReport] = useState(null);
  const [banner, setBanner] = useState(null);

  const [rescheduleTarget, setRescheduleTarget] = useState(null);
  const [newDateInput, setNewDateInput] = useState("");

  const [completeTarget, setCompleteTarget] = useState(null);
  const [loyaltyCodeInput, setLoyaltyCodeInput] = useState("");

  const [historyStay, setHistoryStay] = useState(null);
  const [historyLogs, setHistoryLogs] = useState([]);

  async function loadStays(petName = petNameFilter, status = statusFilter) {
    setLoadingStays(true);
    try {
      const data = await fetchStays({ petName, status });
      setStays(data);
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    } finally {
      setLoadingStays(false);
    }
  }

  async function loadReport(date = reportDate, silent = false) {
    try {
      const data = await fetchDailyReport(date);
      setReport(data);
    } catch (err) {
      if (!silent) {
        setBanner({ type: "err", text: err.message });
      }
    }
  }

  useEffect(() => {
    fetchHealth()
      .then((data) => setToday(data.today || "2026-12-20"))
      .catch(() =>
        setBanner({ type: "err", text: "Chưa kết nối được Backend tại cổng 8080." })
      );
    loadStays("", "");
    loadReport("2026-12-26", true);
  }, []);

  async function handleCreateStay(e) {
    e.preventDefault();
    try {
      const created = await createStay({
        petName: form.petName,
        ownerName: form.ownerName,
        kennelType: form.kennelType,
        checkInDate: form.checkInDate,
        nights: Number(form.nights),
      });
      setBanner({
        type: "ok",
        text: `Đã tạo đơn #${created.id} cho ${created.petName} (${formatVnd(created.totalPrice)}).`,
      });
      setForm(INITIAL_FORM);
      await loadStays();
      if (reportDate) {
        await loadReport(reportDate, true);
      }
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function handleCancelStay(stay) {
    try {
      const updated = await cancelStay(stay.id);
      setBanner({
        type: "ok",
        text: `Đã huỷ đơn #${updated.id} (${updated.petName}).`,
      });
      await loadStays();
      if (reportDate) {
        await loadReport(reportDate, true);
      }
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  function openReschedulePanel(stay) {
    setRescheduleTarget(stay);
    setNewDateInput(stay.checkInDate);
    setCompleteTarget(null);
  }

  async function handleConfirmReschedule(e) {
    e.preventDefault();
    if (!rescheduleTarget) return;
    try {
      const result = await rescheduleStay(rescheduleTarget.id, newDateInput);
      setBanner({
        type: "ok",
        text: `Đã đổi lịch đơn #${result.stay.id} sang ${result.stay.checkInDate}. Phí lần này: ${formatVnd(result.fee)}.`,
      });
      setHistoryStay(result.stay);
      setHistoryLogs(result.history || []);
      setRescheduleTarget(null);
      await loadStays();
      if (reportDate) {
        await loadReport(reportDate, true);
      }
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function handleViewHistory(stay) {
    try {
      const logs = await fetchRescheduleHistory(stay.id);
      setHistoryStay(stay);
      setHistoryLogs(logs);
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  function openCompletePanel(stay) {
    setCompleteTarget(stay);
    setLoyaltyCodeInput("");
    setRescheduleTarget(null);
  }

  async function handleConfirmComplete(e) {
    e.preventDefault();
    if (!completeTarget) return;
    try {
      const updated = await completeStay(completeTarget.id, loyaltyCodeInput);
      setBanner({
        type: "ok",
        text: `Đã hoàn tất đơn #${updated.id}. Giảm giá: ${formatVnd(updated.discount)}, Thực thu: ${formatVnd(updated.finalAmount)}.`,
      });
      setCompleteTarget(null);
      setLoyaltyCodeInput("");
      await loadStays();
      if (reportDate) {
        await loadReport(reportDate, true);
      }
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  return (
    <div>
      <h1>PawCare - Quản lý lịch lưu trú thú cưng</h1>
      <div className="meta">Ngày hệ thống (TODAY): {today}</div>

      {banner && <div className={`banner ${banner.type}`}>{banner.text}</div>}

      <div className="card">
        <h3>Tạo đơn lưu trú mới</h3>
        <form className="form-grid" onSubmit={handleCreateStay}>
          <input
            placeholder="Tên thú cưng"
            value={form.petName}
            onChange={(e) => setForm({ ...form, petName: e.target.value })}
            required
          />
          <input
            placeholder="Tên chủ nuôi"
            value={form.ownerName}
            onChange={(e) => setForm({ ...form, ownerName: e.target.value })}
            required
          />
          <select
            value={form.kennelType}
            onChange={(e) => setForm({ ...form, kennelType: e.target.value })}
          >
            <option value="SMALL">Chuồng SMALL (200.000/đêm)</option>
            <option value="LARGE">Chuồng LARGE (250.000/đêm)</option>
          </select>
          <input
            type="date"
            value={form.checkInDate}
            onChange={(e) => setForm({ ...form, checkInDate: e.target.value })}
            required
          />
          <input
            type="number"
            min="1"
            max="30"
            value={form.nights}
            onChange={(e) => setForm({ ...form, nights: e.target.value })}
            required
          />
          <button type="submit">Đặt lịch</button>
        </form>
      </div>

      <div className="card">
        <h3>Danh sách đơn lưu trú</h3>
        <div className="filter-row">
          <input
            placeholder="Tìm theo tên thú cưng..."
            value={petNameFilter}
            onChange={(e) => setPetNameFilter(e.target.value)}
          />
          <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}>
            <option value="">Tất cả trạng thái</option>
            <option value="BOOKED">BOOKED</option>
            <option value="CANCELLED">CANCELLED</option>
            <option value="COMPLETED">COMPLETED</option>
          </select>
          <button type="button" onClick={() => loadStays(petNameFilter, statusFilter)}>
            Lọc
          </button>
          <button
            type="button"
            className="secondary"
            onClick={() => {
              setPetNameFilter("");
              setStatusFilter("");
              loadStays("", "");
            }}
          >
            Đặt lại
          </button>
        </div>

        <table>
          <thead>
            <tr>
              <th>ID</th>
              <th>Thú cưng</th>
              <th>Chủ nuôi</th>
              <th>Chuồng</th>
              <th>Ngày nhận</th>
              <th>Số đêm</th>
              <th>Tổng tiền</th>
              <th>Phí đổi</th>
              <th>Lần đổi</th>
              <th>Giảm giá / Thực thu</th>
              <th>Trạng thái</th>
              <th>Thao tác</th>
            </tr>
          </thead>
          <tbody>
            {loadingStays ? (
              <tr>
                <td colSpan="12">Đang tải danh sách...</td>
              </tr>
            ) : stays.length === 0 ? (
              <tr>
                <td colSpan="12">Không có đơn lưu trú phù hợp.</td>
              </tr>
            ) : (
              stays.map((stay) => (
                <tr key={stay.id}>
                  <td>{stay.id}</td>
                  <td>{stay.petName}</td>
                  <td>{stay.ownerName}</td>
                  <td>{stay.kennelType}</td>
                  <td>{stay.checkInDate}</td>
                  <td>{stay.nights}</td>
                  <td>{formatVnd(stay.totalPrice)}</td>
                  <td>{formatVnd(stay.totalFee || 0)}</td>
                  <td>{stay.rescheduleCount || 0}</td>
                  <td>
                    {stay.status === "COMPLETED"
                      ? `${formatVnd(stay.discount || 0)} / ${formatVnd(stay.finalAmount)}`
                      : "-"}
                  </td>
                  <td>
                    <span className={`badge badge-${stay.status}`}>{stay.status}</span>
                  </td>
                  <td>
                    <div className="action-group">
                      {stay.status === "BOOKED" && (
                        <>
                          <button
                            type="button"
                            className="secondary"
                            onClick={() => openReschedulePanel(stay)}
                          >
                            Đổi lịch
                          </button>
                          <button type="button" onClick={() => openCompletePanel(stay)}>
                            Hoàn tất
                          </button>
                          <button
                            type="button"
                            className="danger"
                            onClick={() => handleCancelStay(stay)}
                          >
                            Huỷ
                          </button>
                        </>
                      )}
                      <button
                        type="button"
                        className="secondary"
                        onClick={() => handleViewHistory(stay)}
                      >
                        Lịch sử
                      </button>
                    </div>
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>

      {rescheduleTarget && (
        <div className="card">
          <h3>
            Đổi ngày nhận chuồng – Đơn #{rescheduleTarget.id} ({rescheduleTarget.petName}, ngày hiện
            tại: {rescheduleTarget.checkInDate})
          </h3>
          <form className="filter-row" onSubmit={handleConfirmReschedule}>
            <input
              type="date"
              value={newDateInput}
              onChange={(e) => setNewDateInput(e.target.value)}
              required
            />
            <button type="submit">Xác nhận đổi lịch</button>
            <button
              type="button"
              className="secondary"
              onClick={() => setRescheduleTarget(null)}
            >
              Đóng
            </button>
          </form>
        </div>
      )}

      {completeTarget && (
        <div className="card">
          <h3>
            Hoàn tất đơn & Thanh toán – Đơn #{completeTarget.id} ({completeTarget.petName},{" "}
            {completeTarget.nights} đêm)
          </h3>
          <form className="filter-row" onSubmit={handleConfirmComplete}>
            <input
              placeholder="Mã ưu đãi (tuỳ chọn, VD: PAW10)"
              value={loyaltyCodeInput}
              onChange={(e) => setLoyaltyCodeInput(e.target.value)}
            />
            <button type="submit">Xác nhận hoàn tất</button>
            <button
              type="button"
              className="secondary"
              onClick={() => setCompleteTarget(null)}
            >
              Đóng
            </button>
          </form>
        </div>
      )}

      {historyStay && (
        <div className="card">
          <div className="card-header-row">
            <h3>
              Lịch sử đổi lịch – Đơn #{historyStay.id} ({historyStay.petName})
            </h3>
            <button type="button" className="secondary" onClick={() => setHistoryStay(null)}>
              Đóng
            </button>
          </div>
          {historyLogs.length === 0 ? (
            <p className="muted">Đơn này chưa có lần đổi lịch nào.</p>
          ) : (
            <table>
              <thead>
                <tr>
                  <th>Lần</th>
                  <th>Ngày cũ</th>
                  <th>Ngày mới</th>
                  <th>Báo trước (ngày)</th>
                  <th>Phí đổi</th>
                  <th>Ngày thực hiện</th>
                </tr>
              </thead>
              <tbody>
                {historyLogs.map((log, index) => (
                  <tr key={log.id}>
                    <td>{index + 1}</td>
                    <td>{log.oldDate}</td>
                    <td>{log.newDate}</td>
                    <td>{log.daysBefore}</td>
                    <td>{formatVnd(log.fee)}</td>
                    <td>{log.performedDate}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      )}

      <div className="card">
        <h3>Báo cáo công suất và doanh thu theo ngày</h3>
        <div className="filter-row">
          <input
            type="date"
            value={reportDate}
            onChange={(e) => setReportDate(e.target.value)}
          />
          <button type="button" onClick={() => loadReport(reportDate)}>
            Xem báo cáo
          </button>
        </div>

        {report && (
          <div className="report-grid">
            <div className="report-box">
              <h4>Công suất chuồng BOOKED ({report.date})</h4>
              <p>
                <strong>SMALL:</strong> {report.smallCapacity.used}/{report.smallCapacity.limit} đã
                dùng (Còn trống: {report.smallCapacity.remaining})
              </p>
              <p>
                <strong>LARGE:</strong> {report.largeCapacity.used}/{report.largeCapacity.limit} đã
                dùng (Còn trống: {report.largeCapacity.remaining})
              </p>
            </div>
            <div className="report-box">
              <h4>Doanh thu đơn COMPLETED ({report.date})</h4>
              <p>
                <strong>Số đơn hoàn tất:</strong> {report.completedCount}
              </p>
              <p>
                <strong>Doanh thu gốc (totalPrice):</strong> {formatVnd(report.totalPrice)}
              </p>
              <p>
                <strong>Tổng phí đổi lịch (totalFee):</strong> {formatVnd(report.totalFee)}
              </p>
              <p>
                <strong>Tổng giảm giá (discount):</strong> {formatVnd(report.totalDiscount)}
              </p>
              <p>
                <strong>Doanh thu thực thu (finalAmount):</strong>{" "}
                {formatVnd(report.totalFinalAmount)}
              </p>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
