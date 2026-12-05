import { Component, signal } from '@angular/core';

type WorkflowStep = 'upload' | 'analyzing' | 'speakers' | 'assembling' | 'complete';

interface Speaker {
  id: string;
  label: string;
  segments: number;
  totalDuration: string;
  moments: string[];
}

@Component({
  selector: 'app-root',
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  protected readonly step = signal<WorkflowStep>('upload');
  protected readonly selectedFile = signal<File | null>(null);
  protected readonly selectedSpeakerId = signal<string | null>(null);
  protected readonly dragActive = signal(false);
  protected readonly errorMessage = signal<string | null>(null);

  protected readonly speakers: Speaker[] = [
    {
      id: 'speaker-0',
      label: 'Speaker 1',
      segments: 8,
      totalDuration: '4 min 32 sec',
      moments: ['00:18–00:46', '02:14–02:51', '05:32–06:04'],
    },
    {
      id: 'speaker-1',
      label: 'Speaker 2',
      segments: 6,
      totalDuration: '3 min 08 sec',
      moments: ['00:47–01:12', '03:06–03:42', '07:10–07:38'],
    },
  ];

  private readonly maxFileSize = 2 * 1024 * 1024 * 1024;
  private readonly allowedExtensions = ['.mp4', '.mov'];

  protected onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (file) this.setFile(file);
    input.value = '';
  }

  protected onDrop(event: DragEvent): void {
    event.preventDefault();
    this.dragActive.set(false);
    const file = event.dataTransfer?.files[0];
    if (file) this.setFile(file);
  }

  protected onDragOver(event: DragEvent): void {
    event.preventDefault();
    this.dragActive.set(true);
  }

  protected onDragLeave(event: DragEvent): void {
    event.preventDefault();
    this.dragActive.set(false);
  }

  protected startAnalysis(): void {
    if (!this.selectedFile()) return;

    this.step.set('analyzing');
    window.setTimeout(() => {
      if (this.step() === 'analyzing') this.step.set('speakers');
    }, 1400);
  }

  protected chooseSpeaker(speakerId: string): void {
    this.selectedSpeakerId.set(speakerId);
  }

  protected startAssembly(): void {
    if (!this.selectedSpeakerId()) return;

    this.step.set('assembling');
    window.setTimeout(() => {
      if (this.step() === 'assembling') this.step.set('complete');
    }, 1400);
  }

  protected reset(): void {
    this.step.set('upload');
    this.selectedFile.set(null);
    this.selectedSpeakerId.set(null);
    this.errorMessage.set(null);
  }

  protected formatFileSize(size: number): string {
    if (size < 1024 * 1024) return `${Math.max(1, Math.round(size / 1024))} KB`;
    return `${(size / (1024 * 1024)).toFixed(1)} MB`;
  }

  protected get selectedSpeaker(): Speaker | undefined {
    return this.speakers.find((speaker) => speaker.id === this.selectedSpeakerId());
  }

  private setFile(file: File): void {
    this.errorMessage.set(null);
    const extension = file.name.slice(file.name.lastIndexOf('.')).toLowerCase();

    if (!this.allowedExtensions.includes(extension)) {
      this.errorMessage.set('Choose an MP4 or MOV video to continue.');
      return;
    }

    if (file.size > this.maxFileSize) {
      this.errorMessage.set('This demo accepts files up to 2 GB.');
      return;
    }

    this.selectedFile.set(file);
  }
}
