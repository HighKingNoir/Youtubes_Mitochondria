import { Directive, ElementRef, EventEmitter, inject, Input, OnDestroy, OnInit, Output } from '@angular/core';

@Directive({
  selector: '[appObserveElement]',
})
export class ObserveElement implements OnInit, OnDestroy {
  private elementRef = inject(ElementRef);
  private observer!: IntersectionObserver;

  // Emits when element enters or exits the viewport
  @Output() isIntersecting = new EventEmitter<boolean>();

  // Optional threshold (0.0 = edge touches screen, 1.0 = fully visible)
  @Input() threshold = 0.1;

  ngOnInit() {
    this.observer = new IntersectionObserver(
      ([entry]) => {
        if (entry.isIntersecting) {
          this.isIntersecting.emit(true);
        }
      },
      { threshold: this.threshold }
    );

    this.observer.observe(this.elementRef.nativeElement);
  }

  ngOnDestroy() {
    if (this.observer) {
      this.observer.disconnect();
    }
  }
}
