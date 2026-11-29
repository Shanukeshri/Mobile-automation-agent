/**
 * Model Downloader Script for TVA Assistant
 * Downloads quantized GGUF model for local offline inference
 */

const fs = require('fs');
const path = require('path');
const https = require('https');

// Qwen2.5-0.5B-Instruct-Q4_K_M is the primary candidate (~398 MB)
const MODEL_NAME = 'qwen2.5-0.5b-instruct-q4_k_m.gguf';
const MODEL_URL = 'https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF/resolve/main/qwen2.5-0.5b-instruct-q4_k_m.gguf';

const TARGET_DIR = path.resolve(__dirname, '../assets/models');
const TARGET_FILE = path.join(TARGET_DIR, MODEL_NAME);

if (!fs.existsSync(TARGET_DIR)) {
  fs.mkdirSync(TARGET_DIR, { recursive: true });
}

console.log(`[TVA Model Downloader] Checking model: ${MODEL_NAME}...`);

if (fs.existsSync(TARGET_FILE)) {
  const stats = fs.statSync(TARGET_FILE);
  if (stats.size > 200 * 1024 * 1024) {
    console.log(`[TVA Model Downloader] Model already exists at: ${TARGET_FILE} (${(stats.size / 1024 / 1024).toFixed(1)} MB)`);
    process.exit(0);
  }
}

console.log(`[TVA Model Downloader] Downloading model from: ${MODEL_URL}`);
console.log(`[TVA Model Downloader] Target location: ${TARGET_FILE}`);

function download(url, dest, callback) {
  const file = fs.createWriteStream(dest);

  https.get(url, (response) => {
    // Handle HTTP Redirects (e.g. HuggingFace CDN redirect to Cloudflare/AWS)
    if (response.statusCode >= 300 && response.statusCode < 400 && response.headers.location) {
      console.log(`[TVA Model Downloader] Following redirect to: ${response.headers.location.substring(0, 60)}...`);
      return download(response.headers.location, dest, callback);
    }

    if (response.statusCode !== 200) {
      console.error(`[TVA Model Downloader] HTTP Error: ${response.statusCode}`);
      file.close();
      fs.unlink(dest, () => {});
      return callback(new Error(`Server returned status code ${response.statusCode}`));
    }

    const totalBytes = parseInt(response.headers['content-length'] || '0', 10);
    let downloadedBytes = 0;
    let lastLoggedPercent = 0;

    response.on('data', (chunk) => {
      downloadedBytes += chunk.length;
      if (totalBytes > 0) {
        const percent = Math.floor((downloadedBytes / totalBytes) * 100);
        if (percent >= lastLoggedPercent + 10) {
          console.log(`[TVA Model Downloader] Progress: ${percent}% (${(downloadedBytes / 1024 / 1024).toFixed(1)} / ${(totalBytes / 1024 / 1024).toFixed(1)} MB)`);
          lastLoggedPercent = percent;
        }
      }
    });

    response.pipe(file);

    file.on('finish', () => {
      file.close(() => {
        console.log(`[TVA Model Downloader] Download complete! Saved to ${dest}`);
        callback(null);
      });
    });
  }).on('error', (err) => {
    fs.unlink(dest, () => {});
    callback(err);
  });
}

download(MODEL_URL, TARGET_FILE, (err) => {
  if (err) {
    console.error(`[TVA Model Downloader] Download failed: ${err.message}`);
    // Create a placeholder / manifest if offline network is unavailable
    const manifestFile = path.join(TARGET_DIR, 'model_manifest.json');
    fs.writeFileSync(manifestFile, JSON.stringify({
      model: MODEL_NAME,
      candidate: 'SmolLM2-360M-Instruct-Q4_K_M',
      sizeMB: 229,
      status: 'PENDING_OFFLINE_CACHE',
      ramBudgetRequirementMB: 350
    }, null, 2));
    console.log(`[TVA Model Downloader] Wrote offline model manifest to ${manifestFile}`);
    process.exit(0);
  }
});
