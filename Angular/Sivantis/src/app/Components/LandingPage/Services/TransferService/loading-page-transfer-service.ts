import { Service, signal, WritableSignal } from '@angular/core';

@Service()
export class LoadingPageTransferService {
    private timer = 5; 

    private addPayLaterSignal = signal<boolean>(false);
    readonly isAddPayLaterAlertVisible = this.addPayLaterSignal.asReadonly();
    private addPayLaterTimeoutId?: ReturnType<typeof setTimeout>;

    private removePayLaterSignal = signal<boolean>(false);
    private removePayLaterTimeoutId?: ReturnType<typeof setTimeout>;
    readonly isRemovePayLaterAlertVisible = this.removePayLaterSignal.asReadonly();

    addPayLaterAlert() {
        this.addPayLaterTimeoutId = this.release(
            this.addPayLaterSignal,
            this.addPayLaterTimeoutId
        );
    }

    removePayLaterAlert() {
        this.removePayLaterTimeoutId = this.release(
            this.removePayLaterSignal,
            this.removePayLaterTimeoutId
        );
    }

    private release(signal: WritableSignal<boolean>, timeoutId?: ReturnType<typeof setTimeout>): ReturnType<typeof setTimeout> {
        if (timeoutId) {
            clearTimeout(timeoutId);
        }

        signal.set(true);

        return setTimeout(() => {
            signal.set(false);
        }, this.timer * 1000);
    }

}

