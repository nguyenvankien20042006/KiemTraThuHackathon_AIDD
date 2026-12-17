async function request(url, options = {}) {
  const response = await fetch(url, {
    headers: {
      "Content-Type": "application/json",
      ...(options.headers || {}),
    },
    ...options,
  });

  const text = await response.text();
  let data = null;
  if (text) {
    try {
      data = JSON.parse(text);
    } catch {
      data = { error: text };
    }
  }

  if (!response.ok) {
    throw new Error((data && data.error) || `Request failed (${response.status})`);
  }
  return data;
}

export function fetchHealth() {
  return request("/api/health");
}

export function fetchStays({ petName = "", status = "" } = {}) {
  const params = new URLSearchParams();
  if (petName.trim() !== "") {
    params.set("petName", petName);
  }
  if (status !== "") {
    params.set("status", status);
  }
  const query = params.toString();
  return request(`/api/stays${query ? `?${query}` : ""}`);
}

export function createStay(payload) {
  return request("/api/stays", {
    method: "POST",
    body: JSON.stringify(payload),
  });
}

export function cancelStay(id) {
  return request(`/api/stays/${id}/cancel`, {
    method: "POST",
  });
}

export function rescheduleStay(id, newDate) {
  return request(`/api/stays/${id}/reschedule`, {
    method: "POST",
    body: JSON.stringify({ newDate }),
  });
}

export function fetchRescheduleHistory(id) {
  return request(`/api/stays/${id}/reschedules`);
}

export function completeStay(id, loyaltyCode) {
  return request(`/api/stays/${id}/complete`, {
    method: "POST",
    body: JSON.stringify({ loyaltyCode: loyaltyCode || null }),
  });
}

export function fetchDailyReport(date) {
  const params = new URLSearchParams();
  if (date) {
    params.set("date", date);
  }
  return request(`/api/reports/daily?${params.toString()}`);
}
