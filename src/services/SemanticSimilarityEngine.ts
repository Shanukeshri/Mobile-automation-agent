/**
 * TVA Autonomous Smartphone Assistant
 * Offline Semantic Similarity Engine
 *
 * Implements Subword-Enhanced Semantic Cosine Similarity (SESCS).
 * - Vectorizes natural language queries into normalized semantic vector spaces.
 * - Employs subword 3-grams and 4-grams for inherent typo and phonetic robustness.
 * - Computes Cosine Similarity against calibrated intent centroids & exemplar prototypes.
 * - Employs mathematically calibrated thresholds from automated grid-search optimization.
 */

import calibratedConfig from '../config/semantic_thresholds.json';

export interface SemanticClassificationResult {
  intent: string;
  packageName: string;
  confidence: number;
  isMatch: boolean;
  scores: Record<string, number>;
}

export class SemanticSimilarityEngine {
  private static readonly CALIBRATED_THRESHOLDS: Record<string, number> = calibratedConfig.calibratedThresholds;
  private static readonly INTENT_PROTOTYPES: Record<string, string[]> = calibratedConfig.intentPrototypes;
  private static readonly INTENT_CENTROIDS: Record<string, Record<string, number>> = calibratedConfig.intentCentroids;
  private static readonly CONCEPT_CLUSTERS: Record<string, Record<string, number>> = calibratedConfig.conceptClusters;
  private static readonly STOPWORDS: Set<string> = new Set(calibratedConfig.stopwords);
  private static readonly IDF_TABLE: Record<string, number> = calibratedConfig.idfTable;

  // Pre-vectorized prototype vectors
  private static prototypeVectors: Record<string, Array<Record<string, number>>> | null = null;

  /**
   * Initializes and caches exemplar prototype vectors in memory.
   */
  private static ensureInitialized(): void {
    if (this.prototypeVectors) return;

    this.prototypeVectors = {};
    for (const [intent, examples] of Object.entries(this.INTENT_PROTOTYPES)) {
      this.prototypeVectors[intent] = examples.map(ex => this.vectorize(ex));
    }
  }

  /**
   * Tokenizes text into word tokens and character 3-grams / 4-grams for subword similarity.
   */
  public static tokenize(text: string): string[] {
    const clean = text.toLowerCase().replace(/[^\w\s+]/g, ' ');
    const words = clean.split(/\s+/).filter(w => w.length > 0);
    const tokens: string[] = [];

    for (const w of words) {
      tokens.push(w);
      // Generate character 3-grams and 4-grams for words >= 3 chars
      if (w.length >= 3 && !/^\d+$/.test(w)) {
        for (let i = 0; i <= w.length - 3; i++) {
          tokens.push(`$${w.substring(i, i + 3)}`);
        }
        if (w.length >= 4) {
          for (let i = 0; i <= w.length - 4; i++) {
            tokens.push(`$$${w.substring(i, i + 4)}`);
          }
        }
      }
    }
    return tokens;
  }

  /**
   * Vectorizes text into an L2-normalized sparse TF-IDF concept vector.
   */
  public static vectorize(text: string): Record<string, number> {
    const tokens = this.tokenize(text);
    const tf: Record<string, number> = {};

    for (const t of tokens) {
      tf[t] = (tf[t] || 0) + 1;
    }

    const vec: Record<string, number> = {};

    for (const [t, count] of Object.entries(tf)) {
      const wIdf = this.IDF_TABLE[t] || 1.0;
      let boost = 1.0;

      // Check concept cluster boosts
      for (const cluster of Object.values(this.CONCEPT_CLUSTERS)) {
        if (cluster[t]) {
          boost = Math.max(boost, cluster[t]);
        }
      }

      // Subword root boosts for typos
      if (t.startsWith('$')) {
        const root = t.replace(/\$/g, '');
        if (['wha', 'hat', 'ats', 'tsa', 'sap', 'app', 'wat', 'wats'].includes(root)) {
          boost = Math.max(boost, 2.5);
        } else if (['ama', 'maz', 'azo', 'zon', 'amz'].includes(root)) {
          boost = Math.max(boost, 2.5);
        } else if (['car', 'art', 'bas', 'ask', 'ske', 'ket'].includes(root)) {
          boost = Math.max(boost, 2.0);
        }
      }

      if (this.STOPWORDS.has(t)) {
        boost *= 0.25;
      }

      vec[t] = (1.0 + Math.log(count)) * wIdf * boost;
    }

    // L2 Normalize
    let sumSq = 0;
    for (const v of Object.values(vec)) {
      sumSq += v * v;
    }
    const norm = Math.sqrt(sumSq);

    if (norm > 0) {
      for (const t of Object.keys(vec)) {
        vec[t] = Number((vec[t] / norm).toFixed(5));
      }
    }

    return vec;
  }

  /**
   * Computes dot product (Cosine Similarity) between two normalized sparse vectors.
   */
  public static cosineSimilarity(v1: Record<string, number>, v2: Record<string, number>): number {
    let score = 0;
    // Iterate over smaller vector for performance
    const [smaller, larger] = Object.keys(v1).length < Object.keys(v2).length ? [v1, v2] : [v2, v1];
    for (const [k, val] of Object.entries(smaller)) {
      if (larger[k] !== undefined) {
        score += val * larger[k];
      }
    }
    return score;
  }

  /**
   * Computes continuous semantic similarity scores against all candidate intents.
   */
  public static computeIntentScores(query: string): Record<string, number> {
    this.ensureInitialized();
    const queryVec = this.vectorize(query);
    const scores: Record<string, number> = {};

    for (const [intent, pVecs] of Object.entries(this.prototypeVectors!)) {
      const centroid = this.INTENT_CENTROIDS[intent];
      const centroidSim = centroid ? this.cosineSimilarity(queryVec, centroid) : 0;

      let maxExemplarSim = 0;
      for (const pv of pVecs) {
        const sim = this.cosineSimilarity(queryVec, pv);
        if (sim > maxExemplarSim) {
          maxExemplarSim = sim;
        }
      }

      // Hybrid combination of exemplar prototype matching and centroid cohesion
      const combined = 0.55 * maxExemplarSim + 0.45 * centroidSim;
      scores[intent] = Number(combined.toFixed(4));
    }

    return scores;
  }

  /**
   * Classifies user query into the winning intent using the calibrated thresholds.
   */
  public static classify(query: string): SemanticClassificationResult {
    const scores = this.computeIntentScores(query);

    let bestIntent = 'device.general_action';
    let bestPackage = 'com.android.launcher';
    let bestScore = 0;
    let isMatch = false;

    // Check WhatsApp
    const waThreshold = this.CALIBRATED_THRESHOLDS['whatsapp.send_message'] || 0.153;
    const waScore = scores['whatsapp.send_message'] || 0;
    if (waScore >= waThreshold && waScore > bestScore) {
      bestIntent = 'whatsapp.send_message';
      bestPackage = 'com.whatsapp';
      bestScore = waScore;
      isMatch = true;
    }

    // Check Amazon
    const amzThreshold = this.CALIBRATED_THRESHOLDS['amazon.add_product_to_cart'] || 0.160;
    const amzScore = scores['amazon.add_product_to_cart'] || 0;
    if (amzScore >= amzThreshold && amzScore > bestScore) {
      bestIntent = 'amazon.add_product_to_cart';
      bestPackage = 'com.amazon.mShop.android.shopping';
      bestScore = amzScore;
      isMatch = true;
    }

    // Check YouTube
    const ytThreshold = this.CALIBRATED_THRESHOLDS['youtube.search_video'] || 0.280;
    const ytScore = scores['youtube.search_video'] || 0;
    if (ytScore >= ytThreshold && ytScore > bestScore) {
      bestIntent = 'youtube.search_video';
      bestPackage = 'com.google.android.youtube';
      bestScore = ytScore;
      isMatch = true;
    }

    return {
      intent: bestIntent,
      packageName: bestPackage,
      confidence: bestScore,
      isMatch,
      scores,
    };
  }

  /**
   * Returns current calibrated thresholds.
   */
  public static getCalibratedThresholds(): Record<string, number> {
    return { ...this.CALIBRATED_THRESHOLDS };
  }
}
