/**
 * VetPassport – Görsel yardımcılar
 * =================================
 * Veriler artık sunucudan (Spring Boot + Thymeleaf) gelir; bu dosyada iş mantığı,
 * LocalStorage veya fetch YOKTUR. Yalnızca arayüz yardımcıları bulunur:
 *
 *  1. Toast bildirimleri (sunucudan gelen flash mesajlar dahil)
 *  2. QR kod üretimi (QRCode.js)
 *  3. Kilo grafiği (Chart.js)
 *  4. Silme / iptal gibi işlemler için onay penceresi (form[data-confirm])
 */

'use strict';

const VP = (() => {

  /* ── 1. Toast Bildirimleri ─────────────────────────────── */

  const toast = {
    show: (message, type = 'info', duration = 3500) => {
      let container = document.getElementById('toast-container');
      if (!container) {
        container = document.createElement('div');
        container.id = 'toast-container';
        document.body.appendChild(container);
      }
      const el = document.createElement('div');
      el.className = `toast ${type}`;
      el.textContent = message;
      container.appendChild(el);
      setTimeout(() => { el.remove(); }, duration);
    },
  };

  /* ── 2. QR Kod ─────────────────────────────────────────── */

  /**
   * Verilen kapsayıcıya QR kod çizer. QRCode.js yüklenemezse çevrim içi servisten görsel kullanır.
   * @param {HTMLElement} container
   * @param {string} text
   * @param {number} [size=120]
   */
  const renderQr = (container, text, size = 120) => {
    if (!container) return;
    container.innerHTML = '';
    try {
      new QRCode(container, {
        text,
        width: size,
        height: size,
        colorDark: '#0f766e',
        colorLight: '#ffffff',
        correctLevel: QRCode.CorrectLevel.M,
      });
    } catch (e) {
      const img = document.createElement('img');
      img.src = `https://api.qrserver.com/v1/create-qr-code/?size=${size}x${size}&data=${encodeURIComponent(text)}`;
      img.className = 'w-28 h-28';
      img.alt = 'QR Kod';
      container.appendChild(img);
    }
  };

  /* ── 3. Kilo Grafiği ───────────────────────────────────── */

  let weightChartInstance = null;

  /**
   * Chart.js ile kilo gelişim çizgi grafiği çizer.
   * @param {HTMLCanvasElement} canvas
   * @param {string[]} labels  – biçimlenmiş tarihler
   * @param {number[]} values  – kilo değerleri
   */
  const renderWeightChart = (canvas, labels, values) => {
    if (!canvas || typeof Chart === 'undefined') return;
    if (weightChartInstance) weightChartInstance.destroy();

    weightChartInstance = new Chart(canvas.getContext('2d'), {
      type: 'line',
      data: {
        labels: labels.length > 0 ? labels : ['Kayıt Yok'],
        datasets: [{
          label: 'Ağırlık (kg)',
          data: values.length > 0 ? values : [0],
          borderColor: '#0d9488',
          backgroundColor: 'rgba(13, 148, 136, 0.1)',
          fill: true,
          tension: 0.35,
          pointBackgroundColor: '#0f766e',
          pointRadius: 6,
          pointHoverRadius: 8,
          borderWidth: 3,
        }],
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        plugins: {
          legend: { display: false },
          tooltip: { callbacks: { label: (ctx) => `${ctx.parsed.y} kg` } },
        },
        scales: {
          y: {
            beginAtZero: false,
            grid: { color: 'rgba(203, 213, 225, 0.4)' },
            ticks: { callback: (val) => `${val} kg`, font: { size: 11 } },
          },
          x: {
            grid: { display: false },
            ticks: { font: { size: 10 } },
          },
        },
      },
    });
  };

  return { toast, renderQr, renderWeightChart };
})();

window.VP = VP;

document.addEventListener('DOMContentLoaded', () => {
  /* Sunucudan gelen flash mesajlarını toast olarak göster */
  document.querySelectorAll('[data-toast]').forEach((el) => {
    const message = el.textContent.trim();
    if (message) VP.toast.show(message, el.dataset.type || 'info', 5000);
  });

  /* data-confirm taşıyan formlar gönderilmeden önce onay iste */
  document.querySelectorAll('form[data-confirm]').forEach((form) => {
    form.addEventListener('submit', (e) => {
      if (!confirm(form.dataset.confirm)) e.preventDefault();
    });
  });
});
