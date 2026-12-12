import { inject, Service, signal } from '@angular/core';
import { NgbAlertConfig } from '@ng-bootstrap/ng-bootstrap';
import { Content } from '../Content/content-service';

export interface Alert {
	type: string;
	message: string;
}

@Service()
export class AlertService {
    private alertConfig = inject(NgbAlertConfig);

    readonly alerts = signal<Alert[]>([]);

    constructor() {
        this.alertConfig.animation = false;
    }

    addAlert(message: string, type: string) {
        const newAlert: Alert = { message, type };

        this.alerts.update(currentAlerts => {
            const updated = [newAlert, ...currentAlerts];
            if (updated.length > 3) {
                updated.pop();
            }
            return updated;
        });

        setTimeout(() => {
            this.removeAlert(newAlert);
        }, 4500);
    }

    removeAlert(alertToRemove: Alert) {
        this.alerts.update(currentAlerts =>
            currentAlerts.filter(a => a !== alertToRemove)
        );
    }
}

