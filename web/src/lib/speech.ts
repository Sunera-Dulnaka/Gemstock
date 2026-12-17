import { api } from "../api/client";
import type { Stone } from "../api/types";

let current: HTMLAudioElement | null = null;

/**
 * Reads a stone's details aloud. Uses the ElevenLabs voice when the server has
 * it set up, otherwise the voice built into the browser, which works offline.
 */
export async function readAloud(stone: Stone, voiceOnServer: boolean): Promise<void> {
  stop();
  if (voiceOnServer) {
    try {
      const audio = new Audio(URL.createObjectURL(await api.speech(stone.id)));
      current = audio;
      await audio.play();
      return;
    } catch {
      // Fall back to the browser voice below.
    }
  }
  const { text } = await api.speechText(stone.id);
  if (!("speechSynthesis" in window)) throw new Error("This browser cannot read text aloud.");
  const utterance = new SpeechSynthesisUtterance(text);
  utterance.rate = 0.95;
  window.speechSynthesis.speak(utterance);
}

export function stop() {
  current?.pause();
  current = null;
  if ("speechSynthesis" in window) window.speechSynthesis.cancel();
}
