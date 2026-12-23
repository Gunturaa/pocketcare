/**
 * PocketCare Cloud Backend v2.0 (Google Apps Script)
 * Serverless webhook for Android companion app:
 * - Multi-wallet balance sync (Wallets sheet: BCA, BRI, DANA, GoPay, Tunai, etc.)
 * - Finance auto-capture logging (Google Sheets, ID-deduplicated) + Daily Budget Guard
 * - Bulking weights, meal logs, and Pita voice notes backup + 1-tap cloud restore
 * - Auto Dashboard sheet with live summary formulas + Monthly PDF export
 * - Cloud storage offload upload (Google Drive, organized by YYYY-MM)
 * - Phishing & security alert logging + 2-way Telegram Bot webhook
 * - Device telemetry & daily summary digest
 */

const SHEETS = {
  DASHBOARD: 'Dashboard',
  WALLETS: 'Wallets',
  FINANCE: 'Finance',
  WEIGHTS: 'Weights',
  MEALS: 'Meals',
  NOTES: 'Notes',
  OFFLOAD: 'OffloadLog',
  SECURITY: 'SecurityAlerts',
  TELEMETRY: 'DeviceLogs'
};

const PROP_KEYS = {
  API_TOKEN: 'POCKETCARE_API_TOKEN',
  SPREADSHEET_ID: 'POCKETCARE_SPREADSHEET_ID',
  DRIVE_ROOT_ID: 'POCKETCARE_DRIVE_ROOT_ID',
  DAILY_BUDGET_LIMIT: 'DAILY_BUDGET_LIMIT',
  TELEGRAM_BOT_TOKEN: 'TELEGRAM_BOT_TOKEN',
  TELEGRAM_CHAT_ID: 'TELEGRAM_CHAT_ID'
};

/**
 * Run this function ONCE from the Apps Script editor (or after updating Code.gs).
 */
function setupProject() {
  const props = PropertiesService.getScriptProperties();

  let token = props.getProperty(PROP_KEYS.API_TOKEN);
  if (!token) {
    token = Utilities.getUuid().replace(/-/g, '');
    props.setProperty(PROP_KEYS.API_TOKEN, token);
  }
  if (!props.getProperty(PROP_KEYS.DAILY_BUDGET_LIMIT)) {
    props.setProperty(PROP_KEYS.DAILY_BUDGET_LIMIT, '50000');
  }

  const ss = getOrCreateSpreadsheet_();
  ensureSheetHeaders_(ss);
  refreshDashboard_(ss);
  const rootFolder = getOrCreateRootFolder_();
  ensureTriggers_();

  const summary = {
    status: 'READY',
    version: '2.0.0',
    apiToken: token,
    dailyBudgetLimit: Number(props.getProperty(PROP_KEYS.DAILY_BUDGET_LIMIT)),
    spreadsheetUrl: ss.getUrl(),
    driveFolderUrl: rootFolder.getUrl(),
    sheets: Object.keys(SHEETS).map(function (k) { return SHEETS[k]; }),
    note: 'Optional: set TELEGRAM_BOT_TOKEN, TELEGRAM_CHAT_ID, DAILY_BUDGET_LIMIT in Script Properties.'
  };
  Logger.log(JSON.stringify(summary, null, 2));
  return summary;
}

function doGet(e) {
  const params = (e && e.parameter) || {};
  const action = params.action || 'health';

  if (action === 'health') {
    return jsonResponse_({ ok: true, service: 'PocketCare Cloud', version: '2.0.0' });
  }

  if (!isAuthorized_(params.token)) {
    return jsonResponse_({ ok: false, error: 'Unauthorized: invalid API token' });
  }

  if (action === 'ping') {
    const ss = getOrCreateSpreadsheet_();
    ensureSheetHeaders_(ss);
    return jsonResponse_({
      ok: true,
      message: 'Connected to PocketCare Cloud v2.0',
      spreadsheetName: ss.getName(),
      serverTime: formatIsoNow_()
    });
  }

  if (action === 'summary') {
    return jsonResponse_({
      ok: true,
      data: computeDailySummaryData_(new Date())
    });
  }

  if (action === 'snapshot' || action === 'pull_snapshot') {
    return handlePullSnapshot_();
  }

  return jsonResponse_({ ok: false, error: 'Unknown GET action: ' + action });
}

function doPost(e) {
  try {
    if (!e || !e.postData || !e.postData.contents) {
      return jsonResponse_({ ok: false, error: 'Empty request body' });
    }

    const payload = JSON.parse(e.postData.contents);

    // Handle 2-way Telegram Bot webhook updates when configured.
    if (payload.update_id && payload.message) {
      return handleTelegramWebhook_(payload.message);
    }

    const token = payload.token || (e.parameter && e.parameter.token) || '';
    if (!isAuthorized_(token)) {
      return jsonResponse_({ ok: false, error: 'Unauthorized: invalid API token' });
    }

    const action = payload.action;
    switch (action) {
      case 'ping': {
        const ss = getOrCreateSpreadsheet_();
        ensureSheetHeaders_(ss);
        return jsonResponse_({ ok: true, message: 'Connected to PocketCare Cloud v2.0', serverTime: formatIsoNow_() });
      }
      case 'summary':
        return jsonResponse_({ ok: true, data: computeDailySummaryData_(new Date()) });
      case 'finance':
        return handleFinance_(payload);
      case 'finance_batch':
        return handleFinanceBatch_(payload);
      case 'sync_wallets':
        return handleSyncWallets_(payload);
      case 'sync_snapshot':
        return handleSyncSnapshot_(payload);
      case 'pull_snapshot':
        return handlePullSnapshot_();
      case 'offload_file':
        return handleOffloadFile_(payload);
      case 'security_alert':
        return handleSecurityAlert_(payload);
      case 'telemetry':
        return handleTelemetry_(payload);
      case 'export_pdf':
        return handleExportMonthlyPdf_();
      default:
        return jsonResponse_({ ok: false, error: 'Unsupported action: ' + action });
    }
  } catch (err) {
    return jsonResponse_({ ok: false, error: String(err && err.message ? err.message : err) });
  }
}

function handleFinance_(payload) {
  const ss = getOrCreateSpreadsheet_();
  ensureSheetHeaders_(ss);
  const sheet = ss.getSheetByName(SHEETS.FINANCE);
  const entry = payload.entry || payload;

  const rowId = String(entry.id || Utilities.getUuid());
  const timestamp = entry.timestamp || formatIsoNow_();
  const direction = entry.direction || 'OUT';
  const amount = Number(entry.amount || 0);
  const merchant = String(entry.merchant || 'Tanpa keterangan').slice(0, 120);
  const sourceApp = String(entry.sourceApp || 'Manual').slice(0, 60);
  const category = String(entry.category || 'Umum').slice(0, 40);
  const rawNote = String(entry.rawNote || '').slice(0, 240);

  sheet.appendRow([rowId, timestamp, direction, amount, merchant, sourceApp, category, rawNote]);
  const budgetWarning = checkBudgetGuard_();

  return jsonResponse_({
    ok: true,
    id: rowId,
    recordedAt: timestamp,
    budgetWarning: budgetWarning
  });
}

function handleFinanceBatch_(payload) {
  const items = Array.isArray(payload.entries) ? payload.entries : [];
  if (items.length === 0) {
    return jsonResponse_({ ok: true, syncedCount: 0, syncedIds: [] });
  }

  const ss = getOrCreateSpreadsheet_();
  ensureSheetHeaders_(ss);
  const sheet = ss.getSheetByName(SHEETS.FINANCE);

  // Deduplicate by ID against existing Finance rows.
  const existingIds = {};
  const lastRow = sheet.getLastRow();
  if (lastRow > 1) {
    const idVals = sheet.getRange(2, 1, lastRow - 1, 1).getValues();
    for (let k = 0; k < idVals.length; k++) {
      const idStr = String(idVals[k][0] || '').trim();
      if (idStr) existingIds[idStr] = true;
    }
  }

  const rows = [];
  const syncedIds = [];

  for (let i = 0; i < items.length; i++) {
    const entry = items[i];
    const rowId = String(entry.id || Utilities.getUuid());
    syncedIds.push(rowId);
    if (existingIds[rowId]) continue;
    existingIds[rowId] = true;
    rows.push([
      rowId,
      entry.timestamp || formatIsoNow_(),
      entry.direction || 'OUT',
      Number(entry.amount || 0),
      String(entry.merchant || 'Tanpa keterangan').slice(0, 120),
      String(entry.sourceApp || 'Manual').slice(0, 60),
      String(entry.category || 'Umum').slice(0, 40),
      String(entry.rawNote || '').slice(0, 240)
    ]);
  }

  if (rows.length > 0) {
    sheet.getRange(sheet.getLastRow() + 1, 1, rows.length, rows[0].length).setValues(rows);
  }
  const budgetWarning = checkBudgetGuard_();

  return jsonResponse_({
    ok: true,
    syncedCount: rows.length,
    syncedIds: syncedIds,
    budgetWarning: budgetWarning
  });
}

function handleSyncWallets_(payload) {
  const ss = getOrCreateSpreadsheet_();
  ensureSheetHeaders_(ss);
  const wallets = Array.isArray(payload.wallets) ? payload.wallets : [];
  const res = writeWalletsSheet_(ss, wallets);
  refreshDashboard_(ss);
  return jsonResponse_({
    ok: true,
    walletsCount: res.count,
    totalBalance: res.totalBalance,
    message: 'Saldo ' + res.count + ' dompet diperbarui di Google Sheets'
  });
}

function handleSyncSnapshot_(payload) {
  const ss = getOrCreateSpreadsheet_();
  ensureSheetHeaders_(ss);

  let walletsRes = { count: 0, totalBalance: 0 };
  if (Array.isArray(payload.wallets) && payload.wallets.length > 0) {
    walletsRes = writeWalletsSheet_(ss, payload.wallets);
  }

  let weightsCount = 0;
  if (Array.isArray(payload.weights) && payload.weights.length > 0) {
    weightsCount = mergeWeightsSheet_(ss, payload.weights);
  }

  let mealsAdded = 0;
  if (Array.isArray(payload.meals) && payload.meals.length > 0) {
    mealsAdded = mergeMealsSheet_(ss, payload.meals);
  }

  let notesCount = 0;
  if (Array.isArray(payload.notes)) {
    notesCount = writeNotesSheet_(ss, payload.notes);
  }

  refreshDashboard_(ss);

  return jsonResponse_({
    ok: true,
    walletsCount: walletsRes.count,
    totalBalance: walletsRes.totalBalance,
    weightsCount: weightsCount,
    mealsAdded: mealsAdded,
    notesCount: notesCount,
    message: 'Snapshot cloud diperbarui (' + walletsRes.count + ' dompet, ' + weightsCount + ' BB, ' + notesCount + ' catatan)'
  });
}

function handlePullSnapshot_() {
  const ss = getOrCreateSpreadsheet_();
  ensureSheetHeaders_(ss);

  const wallets = readWalletsSheet_(ss);
  const weights = readWeightsSheet_(ss);
  const meals = readRecentMealsSheet_(ss, 60);
  const notes = readNotesSheet_(ss);
  const finance = readRecentFinanceSheet_(ss, 80);
  const summary = computeDailySummaryData_(new Date());

  return jsonResponse_({
    ok: true,
    version: '2.0.0',
    serverTime: formatIsoNow_(),
    wallets: wallets,
    finance: finance,
    weights: weights,
    meals: meals,
    notes: notes,
    summary: summary
  });
}

function writeWalletsSheet_(ss, wallets) {
  const sheet = ss.getSheetByName(SHEETS.WALLETS);
  const now = formatIsoNow_();
  const rows = [];
  let totalBalance = 0;

  for (let i = 0; i < wallets.length; i++) {
    const w = wallets[i];
    const id = String(w.id || '').toUpperCase().trim();
    if (!id) continue;
    const bal = Math.max(0, Math.round(Number(w.balance || 0)));
    totalBalance += bal;
    rows.push([
      id,
      String(w.name || id).slice(0, 40),
      String(w.kind || 'BANK').slice(0, 20),
      bal,
      w.isConfigured ? 'YA' : 'TIDAK',
      Number(w.txCount || 0),
      String(w.updatedAt || now)
    ]);
  }

  const lastRow = sheet.getLastRow();
  if (lastRow > 1) {
    sheet.getRange(2, 1, lastRow - 1, 7).clearContent();
  }
  if (rows.length > 0) {
    sheet.getRange(2, 1, rows.length, 7).setValues(rows);
    sheet.getRange(2, 4, rows.length, 1).setNumberFormat('#,##0');
  }
  return { count: rows.length, totalBalance: totalBalance };
}

function readWalletsSheet_(ss) {
  const sheet = ss.getSheetByName(SHEETS.WALLETS);
  const vals = sheet.getDataRange().getValues();
  const out = [];
  for (let i = 1; i < vals.length; i++) {
    const id = String(vals[i][0] || '').trim();
    if (!id) continue;
    out.push({
      id: id,
      name: String(vals[i][1] || id),
      kind: String(vals[i][2] || 'BANK'),
      balance: Number(vals[i][3] || 0),
      isConfigured: String(vals[i][4] || '').toUpperCase() === 'YA' || Number(vals[i][3] || 0) > 0,
      txCount: Number(vals[i][5] || 0),
      updatedAt: String(vals[i][6] || '')
    });
  }
  return out;
}

function mergeWeightsSheet_(ss, incoming) {
  const sheet = ss.getSheetByName(SHEETS.WEIGHTS);
  const map = {};
  const vals = sheet.getDataRange().getValues();
  for (let i = 1; i < vals.length; i++) {
    const d = normalizeDateCell_(vals[i][0]);
    const kg = Number(vals[i][1] || 0);
    if (d && kg > 0) {
      map[d] = { dateIso: d, weightKg: kg, updatedAt: String(vals[i][2] || '') };
    }
  }
  const now = formatIsoNow_();
  for (let j = 0; j < incoming.length; j++) {
    const item = incoming[j];
    const d = normalizeDateCell_(item.dateIso || item.date);
    const kg = Number(item.weightKg || 0);
    if (d && kg > 0) {
      map[d] = { dateIso: d, weightKg: kg, updatedAt: now };
    }
  }
  const dates = Object.keys(map).sort();
  const rows = dates.map(function (d) {
    return [map[d].dateIso, map[d].weightKg, map[d].updatedAt];
  });
  const lastRow = sheet.getLastRow();
  if (lastRow > 1) {
    sheet.getRange(2, 1, lastRow - 1, 3).clearContent();
  }
  if (rows.length > 0) {
    sheet.getRange(2, 1, rows.length, 3).setValues(rows);
    sheet.getRange(2, 1, rows.length, 1).setNumberFormat('@');
  }
  return rows.length;
}

function readWeightsSheet_(ss) {
  const sheet = ss.getSheetByName(SHEETS.WEIGHTS);
  const vals = sheet.getDataRange().getValues();
  const out = [];
  for (let i = 1; i < vals.length; i++) {
    const d = normalizeDateCell_(vals[i][0]);
    const kg = Number(vals[i][1] || 0);
    if (d && kg > 0) {
      out.push({ dateIso: d, weightKg: kg });
    }
  }
  return out;
}

function mergeMealsSheet_(ss, incoming) {
  const sheet = ss.getSheetByName(SHEETS.MEALS);
  const existing = {};
  const lastRow = sheet.getLastRow();
  if (lastRow > 1) {
    const ids = sheet.getRange(2, 1, lastRow - 1, 1).getValues();
    for (let i = 0; i < ids.length; i++) {
      const id = String(ids[i][0] || '').trim();
      if (id) existing[id] = true;
    }
  }
  const rows = [];
  for (let j = 0; j < incoming.length; j++) {
    const m = incoming[j];
    const id = String(m.id || '').trim();
    if (!id || existing[id]) continue;
    existing[id] = true;
    rows.push([
      id,
      normalizeDateCell_(m.dateIso),
      String(m.timestamp || formatIsoNow_()),
      String(m.slotId || ''),
      String(m.foodName || '').slice(0, 120),
      Number(m.calories || 0),
      Number(m.proteinG || 0),
      Number(m.costRp || 0)
    ]);
  }
  if (rows.length > 0) {
    sheet.getRange(sheet.getLastRow() + 1, 1, rows.length, 8).setValues(rows);
  }
  return rows.length;
}

function readRecentMealsSheet_(ss, limit) {
  const sheet = ss.getSheetByName(SHEETS.MEALS);
  const vals = sheet.getDataRange().getValues();
  const out = [];
  const start = Math.max(1, vals.length - limit);
  for (let i = start; i < vals.length; i++) {
    const id = String(vals[i][0] || '').trim();
    if (!id) continue;
    out.push({
      id: id,
      dateIso: normalizeDateCell_(vals[i][1]),
      timestamp: String(vals[i][2] || ''),
      slotId: String(vals[i][3] || ''),
      foodName: String(vals[i][4] || ''),
      calories: Number(vals[i][5] || 0),
      proteinG: Number(vals[i][6] || 0),
      costRp: Number(vals[i][7] || 0)
    });
  }
  return out;
}

function writeNotesSheet_(ss, notes) {
  const sheet = ss.getSheetByName(SHEETS.NOTES);
  const rows = [];
  for (let i = 0; i < notes.length; i++) {
    const n = notes[i];
    const content = String(n.content || '').trim();
    if (!content) continue;
    rows.push([
      String(n.id || (i + 1)),
      String(n.timestamp || formatIsoNow_()),
      content.slice(0, 500)
    ]);
  }
  const lastRow = sheet.getLastRow();
  if (lastRow > 1) {
    sheet.getRange(2, 1, lastRow - 1, 3).clearContent();
  }
  if (rows.length > 0) {
    sheet.getRange(2, 1, rows.length, 3).setValues(rows);
  }
  return rows.length;
}

function readNotesSheet_(ss) {
  const sheet = ss.getSheetByName(SHEETS.NOTES);
  const vals = sheet.getDataRange().getValues();
  const out = [];
  for (let i = 1; i < vals.length; i++) {
    const content = String(vals[i][2] || '').trim();
    if (!content) continue;
    out.push({
      id: String(vals[i][0] || i),
      timestamp: String(vals[i][1] || ''),
      content: content
    });
  }
  return out;
}

function readRecentFinanceSheet_(ss, limit) {
  const sheet = ss.getSheetByName(SHEETS.FINANCE);
  const vals = sheet.getDataRange().getValues();
  const out = [];
  const start = Math.max(1, vals.length - limit);
  for (let i = start; i < vals.length; i++) {
    const id = String(vals[i][0] || '').trim();
    if (!id) continue;
    out.push({
      id: id,
      timestamp: String(vals[i][1] || ''),
      direction: String(vals[i][2] || 'OUT'),
      amount: Number(vals[i][3] || 0),
      merchant: String(vals[i][4] || ''),
      sourceApp: String(vals[i][5] || 'Manual'),
      category: String(vals[i][6] || 'Umum'),
      rawNote: String(vals[i][7] || '')
    });
  }
  return out;
}

function checkBudgetGuard_() {
  const limit = Number(PropertiesService.getScriptProperties().getProperty(PROP_KEYS.DAILY_BUDGET_LIMIT) || 0);
  if (limit <= 0) return '';
  const summary = computeDailySummaryData_(new Date());
  if (summary.totalOut > limit) {
    const msg = 'Budget Guard: Pengeluaran hari ini Rp ' + formatRupiah_(summary.totalOut) +
      ' melebihi batas harian Rp ' + formatRupiah_(limit) + '.';
    sendTelegramIfConfigured_(msg);
    return msg;
  }
  return '';
}

function handleOffloadFile_(payload) {
  const fileName = sanitizeFileName_(payload.fileName || ('file_' + Date.now()));
  const mimeType = payload.mimeType || 'application/octet-stream';
  const base64Data = payload.base64Data || '';
  const originalPath = String(payload.originalPath || '');
  const category = sanitizeFileName_(payload.category || 'General');

  if (!base64Data) {
    return jsonResponse_({ ok: false, error: 'Missing base64Data' });
  }
  if (base64Data.length > 20 * 1024 * 1024) {
    return jsonResponse_({ ok: false, error: 'File exceeds 15MB single-request offload limit' });
  }

  const bytes = Utilities.base64Decode(base64Data);
  const blob = Utilities.newBlob(bytes, mimeType, fileName);

  const monthFolder = getOrCreateMonthlyFolder_(category);
  const file = monthFolder.createFile(blob);

  const ss = getOrCreateSpreadsheet_();
  ensureSheetHeaders_(ss);
  const sheet = ss.getSheetByName(SHEETS.OFFLOAD);
  sheet.appendRow([
    formatIsoNow_(),
    fileName,
    category,
    bytes.length,
    file.getId(),
    file.getUrl(),
    originalPath
  ]);

  return jsonResponse_({
    ok: true,
    fileId: file.getId(),
    fileUrl: file.getUrl(),
    sizeBytes: bytes.length,
    folderName: monthFolder.getName()
  });
}

function handleSecurityAlert_(payload) {
  const ss = getOrCreateSpreadsheet_();
  ensureSheetHeaders_(ss);
  const sheet = ss.getSheetByName(SHEETS.SECURITY);

  const timestamp = payload.timestamp || formatIsoNow_();
  const severity = String(payload.severity || 'HIGH');
  const sourceApp = String(payload.sourceApp || 'Unknown');
  const reason = String(payload.reason || 'Suspicious content detected');
  const snippet = String(payload.snippet || '').slice(0, 240);

  sheet.appendRow([timestamp, severity, sourceApp, reason, snippet]);

  const msg = [
    '[PocketCare Security Alert]',
    'Level: ' + severity,
    'Sumber: ' + sourceApp,
    'Alasan: ' + reason,
    'Cuplikan: ' + snippet
  ].join('\n');
  sendTelegramIfConfigured_(msg);

  return jsonResponse_({ ok: true, loggedAt: timestamp });
}

function handleTelemetry_(payload) {
  const ss = getOrCreateSpreadsheet_();
  ensureSheetHeaders_(ss);
  const sheet = ss.getSheetByName(SHEETS.TELEMETRY);

  sheet.appendRow([
    payload.timestamp || formatIsoNow_(),
    String(payload.deviceName || 'Android'),
    Number(payload.ramFreeMb || 0),
    Number(payload.ramTotalMb || 0),
    Number(payload.storageFreeMb || 0),
    Number(payload.storageTotalMb || 0),
    Number(payload.freedMbToday || 0)
  ]);

  return jsonResponse_({ ok: true });
}

function handleExportMonthlyPdf_() {
  const ss = getOrCreateSpreadsheet_();
  ensureSheetHeaders_(ss);
  refreshDashboard_(ss);
  const pdfFile = exportDashboardToPdf_(ss);
  sendTelegramIfConfigured_('Laporan PDF Bulanan PocketCare siap: ' + pdfFile.getUrl());
  return jsonResponse_({ ok: true, pdfUrl: pdfFile.getUrl(), fileId: pdfFile.getId() });
}

function handleTelegramWebhook_(message) {
  const expectedChat = PropertiesService.getScriptProperties().getProperty(PROP_KEYS.TELEGRAM_CHAT_ID);
  const chatId = String(message.chat && message.chat.id ? message.chat.id : '');
  if (!expectedChat || chatId !== String(expectedChat)) {
    return jsonResponse_({ ok: true });
  }

  const text = String(message.text || '').trim();
  if (text.indexOf('/hariini') === 0 || text.indexOf('/saldo') === 0) {
    const ss = getOrCreateSpreadsheet_();
    ensureSheetHeaders_(ss);
    const s = computeDailySummaryData_(new Date());
    const wallets = readWalletsSheet_(ss).filter(function (w) { return w.isConfigured || w.balance > 0; });
    let totalBal = 0;
    const walletLines = wallets.map(function (w) {
      totalBal += w.balance;
      return '- ' + w.name + ': Rp ' + formatRupiah_(w.balance);
    });
    const parts = [
      'Ringkasan Hari Ini (' + s.date + ')',
      'Keluar: Rp ' + formatRupiah_(s.totalOut),
      'Masuk: Rp ' + formatRupiah_(s.totalIn),
      'Transaksi: ' + s.txCount
    ];
    if (walletLines.length > 0) {
      parts.push('');
      parts.push('Saldo Dompet (Total Rp ' + formatRupiah_(totalBal) + '):');
      parts.push(walletLines.join('\n'));
    }
    sendTelegramIfConfigured_(parts.join('\n'));
  } else if (text.indexOf('/keluar ') === 0) {
    const parts = text.slice(8).trim().split(/\s+/);
    const amt = Number(parts[0].replace(/[^0-9]/g, ''));
    const desc = parts.slice(1).join(' ') || 'Telegram';
    if (amt > 0) {
      handleFinance_({ direction: 'OUT', amount: amt, merchant: desc, sourceApp: 'Telegram', category: 'Telegram' });
      sendTelegramIfConfigured_('Tercatat pengeluaran Rp ' + formatRupiah_(amt) + ' (' + desc + ').');
    }
  } else if (text.indexOf('/status') === 0) {
    const ss = getOrCreateSpreadsheet_();
    const tSheet = ss.getSheetByName(SHEETS.TELEMETRY);
    const last = tSheet.getLastRow();
    if (last > 1) {
      const row = tSheet.getRange(last, 1, 1, 7).getValues()[0];
      sendTelegramIfConfigured_(
        'Status Terakhir ' + row[1] + ' (' + row[0] + ')\n' +
        'RAM bebas: ' + row[2] + ' / ' + row[3] + ' MB\n' +
        'Storage bebas: ' + row[4] + ' / ' + row[5] + ' MB'
      );
    } else {
      sendTelegramIfConfigured_('Belum ada data telemetri perangkat.');
    }
  }
  return jsonResponse_({ ok: true });
}

function runDailySummary() {
  const ss = getOrCreateSpreadsheet_();
  ensureSheetHeaders_(ss);
  refreshDashboard_(ss);
  const summary = computeDailySummaryData_(new Date());
  const wallets = readWalletsSheet_(ss);
  let totalBal = 0;
  for (let i = 0; i < wallets.length; i++) totalBal += wallets[i].balance;

  const text = [
    'PocketCare Ringkasan Harian (' + summary.date + ')',
    'Total Saldo Dompet: Rp ' + formatRupiah_(totalBal),
    'Pengeluaran hari ini: Rp ' + formatRupiah_(summary.totalOut),
    'Pemasukan hari ini: Rp ' + formatRupiah_(summary.totalIn),
    'Jumlah transaksi: ' + summary.txCount,
    'File di-offload ke Drive: ' + summary.offloadCount + ' (' + summary.offloadMb + ' MB)',
    'Peringatan keamanan: ' + summary.securityCount
  ].join('\n');

  sendTelegramIfConfigured_(text);
  Logger.log(text);
}

function runMonthlyPdfReport() {
  handleExportMonthlyPdf_();
}

function refreshDashboard_(ss) {
  let dash = ss.getSheetByName(SHEETS.DASHBOARD);
  if (!dash) {
    dash = ss.insertSheet(SHEETS.DASHBOARD, 0);
  }
  const limit = Number(PropertiesService.getScriptProperties().getProperty(PROP_KEYS.DAILY_BUDGET_LIMIT) || 50000);
  dash.clearContents();
  const rows = [
    ['PocketCare Cloud Dashboard v2.0', 'Diperbarui: ' + formatIsoNow_()],
    ['Metrik', 'Nilai'],
    ['Total Saldo Semua Dompet (Rp)', '=SUM(Wallets!D2:D)'],
    ['Total Pengeluaran (Rp)', '=SUMIF(Finance!C2:C,"OUT",Finance!D2:D)'],
    ['Total Pemasukan (Rp)', '=SUMIF(Finance!C2:C,"IN",Finance!D2:D)'],
    ['Selisih Arus Kas (Rp)', '=B5-B4'],
    ['Total Jumlah Transaksi', '=COUNTA(Finance!A2:A)'],
    ['Batas Budget Harian (Rp)', limit],
    ['Berat Badan Terakhir (kg)', '=IF(COUNTA(Weights!B2:B)>0,INDEX(Weights!B2:B,COUNTA(Weights!B2:B)),0)'],
    ['Total Log Makan', '=COUNTA(Meals!A2:A)'],
    ['Total Catatan Pita', '=COUNTA(Notes!A2:A)'],
    ['Total File Offload ke Drive', '=COUNTA(OffloadLog!A2:A)'],
    ['Total Ruang Dihemat ke Drive (MB)', '=ROUND(SUM(OffloadLog!D2:D)/1048576,2)'],
    ['Total Alert Keamanan', '=COUNTA(SecurityAlerts!A2:A)']
  ];
  dash.getRange(1, 1, rows.length, 2).setValues(rows);
  dash.getRange(3, 2, 4, 1).setNumberFormat('#,##0');
  dash.getRange(8, 2, 1, 1).setNumberFormat('#,##0');
  dash.setColumnWidth(1, 300);
  dash.setColumnWidth(2, 220);
}

function exportDashboardToPdf_(ss) {
  const dash = ss.getSheetByName(SHEETS.DASHBOARD);
  const url = 'https://docs.google.com/spreadsheets/d/' + ss.getId() +
    '/export?format=pdf&gid=' + dash.getSheetId() + '&portrait=true&fitw=true&gridlines=false';
  const res = UrlFetchApp.fetch(url, {
    headers: { Authorization: 'Bearer ' + ScriptApp.getOAuthToken() }
  });
  const monthLabel = Utilities.formatDate(new Date(), 'Asia/Jakarta', 'yyyy-MM');
  const blob = res.getBlob().setName('PocketCare_Report_' + monthLabel + '.pdf');
  const folder = getOrCreateMonthlyFolder_('Reports');
  return folder.createFile(blob);
}

function computeDailySummaryData_(dateObj) {
  const ss = getOrCreateSpreadsheet_();
  ensureSheetHeaders_(ss);
  const targetDate = Utilities.formatDate(dateObj, 'Asia/Jakarta', 'yyyy-MM-dd');

  let totalOut = 0;
  let totalIn = 0;
  let txCount = 0;

  const financeSheet = ss.getSheetByName(SHEETS.FINANCE);
  const fValues = financeSheet.getDataRange().getValues();
  for (let i = 1; i < fValues.length; i++) {
    const ts = String(fValues[i][1] || '');
    if (ts.indexOf(targetDate) === 0) {
      txCount++;
      const dir = String(fValues[i][2] || 'OUT');
      const amt = Number(fValues[i][3] || 0);
      if (dir === 'IN') totalIn += amt;
      else if (dir === 'OUT') totalOut += amt;
    }
  }

  let offloadCount = 0;
  let offloadBytes = 0;
  const offloadSheet = ss.getSheetByName(SHEETS.OFFLOAD);
  const oValues = offloadSheet.getDataRange().getValues();
  for (let i = 1; i < oValues.length; i++) {
    if (String(oValues[i][0] || '').indexOf(targetDate) === 0) {
      offloadCount++;
      offloadBytes += Number(oValues[i][3] || 0);
    }
  }

  let securityCount = 0;
  const secSheet = ss.getSheetByName(SHEETS.SECURITY);
  const sValues = secSheet.getDataRange().getValues();
  for (let i = 1; i < sValues.length; i++) {
    if (String(sValues[i][0] || '').indexOf(targetDate) === 0) {
      securityCount++;
    }
  }

  let totalWalletBalance = 0;
  const walletSheet = ss.getSheetByName(SHEETS.WALLETS);
  const wValues = walletSheet.getDataRange().getValues();
  for (let i = 1; i < wValues.length; i++) {
    totalWalletBalance += Number(wValues[i][3] || 0);
  }

  const limit = Number(PropertiesService.getScriptProperties().getProperty(PROP_KEYS.DAILY_BUDGET_LIMIT) || 50000);
  return {
    date: targetDate,
    totalWalletBalance: totalWalletBalance,
    totalOut: totalOut,
    totalIn: totalIn,
    txCount: txCount,
    dailyBudgetLimit: limit,
    offloadCount: offloadCount,
    offloadMb: Math.round((offloadBytes / (1024 * 1024)) * 10) / 10,
    securityCount: securityCount
  };
}

function isAuthorized_(incomingToken) {
  const expected = PropertiesService.getScriptProperties().getProperty(PROP_KEYS.API_TOKEN);
  if (!expected || !incomingToken) return false;
  return String(incomingToken).trim() === String(expected).trim();
}

function getOrCreateSpreadsheet_() {
  const props = PropertiesService.getScriptProperties();
  const existingId = props.getProperty(PROP_KEYS.SPREADSHEET_ID);
  if (existingId) {
    try {
      return SpreadsheetApp.openById(existingId);
    } catch (e) {
      // Recreate below if removed.
    }
  }
  const ss = SpreadsheetApp.create('PocketCare Cloud Database');
  props.setProperty(PROP_KEYS.SPREADSHEET_ID, ss.getId());
  ensureSheetHeaders_(ss);
  return ss;
}

function ensureSheetHeaders_(ss) {
  const schema = {};
  schema[SHEETS.WALLETS] = ['ID', 'Name', 'Kind', 'Balance', 'Configured', 'TxCount', 'UpdatedAt'];
  schema[SHEETS.FINANCE] = ['ID', 'Timestamp', 'Direction', 'Amount', 'Merchant', 'SourceApp', 'Category', 'RawNote'];
  schema[SHEETS.WEIGHTS] = ['Date', 'WeightKg', 'UpdatedAt'];
  schema[SHEETS.MEALS] = ['ID', 'Date', 'Timestamp', 'Slot', 'FoodName', 'Calories', 'ProteinG', 'CostRp'];
  schema[SHEETS.NOTES] = ['ID', 'Timestamp', 'Content'];
  schema[SHEETS.OFFLOAD] = ['Timestamp', 'FileName', 'Category', 'SizeBytes', 'DriveFileId', 'DriveUrl', 'OriginalPath'];
  schema[SHEETS.SECURITY] = ['Timestamp', 'Severity', 'SourceApp', 'Reason', 'Snippet'];
  schema[SHEETS.TELEMETRY] = ['Timestamp', 'DeviceName', 'RamFreeMB', 'RamTotalMB', 'StorageFreeMB', 'StorageTotalMB', 'FreedMBToday'];

  Object.keys(schema).forEach(function (name) {
    let sheet = ss.getSheetByName(name);
    if (!sheet) {
      sheet = ss.insertSheet(name);
    }
    if (sheet.getLastRow() === 0) {
      sheet.appendRow(schema[name]);
      sheet.setFrozenRows(1);
    }
  });

  const defaultSheet = ss.getSheetByName('Sheet1');
  if (defaultSheet && ss.getSheets().length > 1) {
    ss.deleteSheet(defaultSheet);
  }
}

function getOrCreateRootFolder_() {
  const props = PropertiesService.getScriptProperties();
  const folderId = props.getProperty(PROP_KEYS.DRIVE_ROOT_ID);
  if (folderId) {
    try {
      return DriveApp.getFolderById(folderId);
    } catch (e) {
      // Recreate below if removed.
    }
  }
  const folder = DriveApp.createFolder('PocketCare_Cloud_Offload');
  props.setProperty(PROP_KEYS.DRIVE_ROOT_ID, folder.getId());
  return folder;
}

function getOrCreateMonthlyFolder_(category) {
  const root = getOrCreateRootFolder_();
  const ym = Utilities.formatDate(new Date(), 'Asia/Jakarta', 'yyyy-MM');
  const folderName = ym + '_' + category;
  const existing = root.getFoldersByName(folderName);
  if (existing.hasNext()) {
    return existing.next();
  }
  return root.createFolder(folderName);
}

function ensureTriggers_() {
  const triggers = ScriptApp.getProjectTriggers();
  const hasDaily = triggers.some(function (t) { return t.getHandlerFunction() === 'runDailySummary'; });
  if (!hasDaily) {
    ScriptApp.newTrigger('runDailySummary').timeBased().atHour(21).everyDays(1).create();
  }
  const hasMonthly = triggers.some(function (t) { return t.getHandlerFunction() === 'runMonthlyPdfReport'; });
  if (!hasMonthly) {
    ScriptApp.newTrigger('runMonthlyPdfReport').timeBased().onMonthDay(1).atHour(8).create();
  }
}

function sendTelegramIfConfigured_(text) {
  const props = PropertiesService.getScriptProperties();
  const botToken = props.getProperty(PROP_KEYS.TELEGRAM_BOT_TOKEN);
  const chatId = props.getProperty(PROP_KEYS.TELEGRAM_CHAT_ID);
  if (!botToken || !chatId) return;

  try {
    UrlFetchApp.fetch('https://api.telegram.org/bot' + botToken + '/sendMessage', {
      method: 'post',
      contentType: 'application/json',
      payload: JSON.stringify({ chat_id: chatId, text: text }),
      muteHttpExceptions: true
    });
  } catch (e) {
    Logger.log('Telegram send failed: ' + e);
  }
}

function normalizeDateCell_(val) {
  if (!val) return '';
  if (val instanceof Date) {
    return Utilities.formatDate(val, 'Asia/Jakarta', 'yyyy-MM-dd');
  }
  const s = String(val).trim();
  return s.length >= 10 ? s.slice(0, 10) : s;
}

function sanitizeFileName_(name) {
  return String(name).replace(/[^a-zA-Z0-9._-]/g, '_').slice(0, 100);
}

function formatIsoNow_() {
  return Utilities.formatDate(new Date(), 'Asia/Jakarta', "yyyy-MM-dd'T'HH:mm:ssXXX");
}

function formatRupiah_(num) {
  return Math.round(Number(num || 0)).toString().replace(/\B(?=(\d{3})+(?!\d))/g, '.');
}

function jsonResponse_(obj) {
  return ContentService
    .createTextOutput(JSON.stringify(obj))
    .setMimeType(ContentService.MimeType.JSON);
}
