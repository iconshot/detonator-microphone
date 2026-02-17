import Detonator from "detonator";

export interface MicrophoneMedia {
  source: string;
  duration: number;
}

export class Microphone {
  public static async requestPermission(): Promise<boolean> {
    return await Detonator.request(
      "com.iconshot.detonator.microphone::requestPermission",
    ).fetchAndDecode();
  }

  public static async startRecording(): Promise<MicrophoneMedia> {
    return await Detonator.request(
      "com.iconshot.detonator.microphone::startRecording",
    ).fetchAndDecode();
  }

  public static async stopRecording(): Promise<void> {
    await Detonator.request(
      "com.iconshot.detonator.microphone::stopRecording",
    ).fetch();
  }
}
