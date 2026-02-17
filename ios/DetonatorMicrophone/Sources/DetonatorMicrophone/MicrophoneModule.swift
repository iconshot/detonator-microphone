import Foundation
import AVFoundation

import Detonator

public class MicrophoneModule: Module {
    private var audioRecorder: AVAudioRecorder?
    
    private var onEndCallback: (() -> Void)?
    
    public override func setUp() -> Void {
        detonator.setRequestListener("com.iconshot.detonator.microphone::requestPermission") { promise, value, edge in
            let status = AVAudioSession.sharedInstance().recordPermission
            
            switch status {
            case .granted:
                promise.resolve(true)

            case .denied:
                promise.resolve(false)

            case .undetermined:
                AVAudioSession.sharedInstance().requestRecordPermission { granted in
                    promise.resolve(granted)
                }

            @unknown default:
                promise.resolve(false)
            }
        }
        
        detonator.setRequestListener("com.iconshot.detonator.microphone::startRecording") { promise, value, edge in
            if self.audioRecorder != nil {
                promise.reject("Media is already being recorded.")
                
                return
            }
            
            let audioSession = AVAudioSession.sharedInstance()

            do {
                try audioSession.setCategory(.playAndRecord, mode: .default)
                try audioSession.setActive(true)

                let url = self.createFileURL()
                
                let startTime = Date()
                
                self.onEndCallback = {
                    let duration = Int(Date().timeIntervalSince(startTime) * 1000)

                    let media = MicrophoneMedia(
                        source: "file://\(url.path)",
                        duration: duration
                    )
                    
                    promise.resolve(media)
                }

                let settings: [String: Any] = [
                    AVFormatIDKey: kAudioFormatMPEG4AAC,
                    AVSampleRateKey: 44100,
                    AVNumberOfChannelsKey: 1,
                    AVEncoderAudioQualityKey: AVAudioQuality.high.rawValue
                ]

                self.audioRecorder = try AVAudioRecorder(url: url, settings: settings)
                
                self.audioRecorder!.record()
            } catch {
                promise.reject(error.localizedDescription)
                
                self.audioRecorder = nil
                self.onEndCallback = nil
            }
        }
        
        detonator.setRequestListener("com.iconshot.detonator.microphone::stopRecording") { promise, value, edge in
            if self.audioRecorder == nil {
                promise.reject("Media is not being recorded.")
                
                return
            }
            
            promise.resolve()

            self.audioRecorder!.stop()
            
            self.onEndCallback!()
            
            self.audioRecorder = nil
            self.onEndCallback = nil
        }
    }
    
    private func createFileURL() -> URL {
        let fileManager = FileManager.default
        
        let directory = fileManager.temporaryDirectory
            .appendingPathComponent("com.iconshot.detonator.microphone")
                
        if !fileManager.fileExists(atPath: directory.path) {
            try? fileManager.createDirectory(at: directory, withIntermediateDirectories: true, attributes: nil)
        }
        
        let url = directory
            .appendingPathComponent(UUID().uuidString)
            .appendingPathExtension("m4a")
        
        return url
    }
    
    public struct MicrophoneMedia: Encodable {
        let source: String
        let duration: Int
    }
}
