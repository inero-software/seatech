import {
  Component,
  ElementRef,
  EventEmitter,
  inject,
  Input,
  NgZone,
  OnDestroy,
  OnInit,
  AfterViewInit,
  Output,
  ViewChild,
} from '@angular/core';
import { ProgressSpinnerModule } from 'primeng/progressspinner';
import { Quay } from '../../../models/quay.model';
import { Subject, takeUntil } from 'rxjs';
import { QuayService } from '../../../services/quay.service';
import { ProposedDockingPositionDTO } from '../../../models/map-selection.model';
import { FormGroup } from "@angular/forms";
import { NoaDTO } from "../../noa/models/form-models";
import html2canvas from 'html2canvas';
import { TranslocoDirective } from '@jsverse/transloco';
import { NoaDifferenceService } from "../../../services/noa-difference.service";

declare var OpenSeadragon: any;

@Component({
  selector: 'app-map-vesselfinder',
  standalone: true,
  imports: [ProgressSpinnerModule, TranslocoDirective],
  templateUrl: './map-vesselfinder.component.html',
  styleUrl: './map-vesselfinder.component.scss',
})
export class MapVesselfinderComponent implements OnInit, AfterViewInit, OnDestroy {
  @Input() quays: Quay[] = [];
  @Output() mapInitialized = new EventEmitter<void>();
  @Output() selectionChanged = new EventEmitter<ProposedDockingPositionDTO | null>();
  @Input() fittingQuays: Quay[] = [];
  @Input() calendarData: FormGroup | undefined;
  @Input() noa?: NoaDTO;
  @Input() formattedDifferences: { [bid: string]: { [key: string]: { original: any; edited: any; headerOnly?: boolean } } } = {};
  @Input() selectedEntry?: any;

  @ViewChild('container') container!: ElementRef;

  viewer: any;
  selection: any;
  private currentSelection: ProposedDockingPositionDTO | null = null;

  initialized: boolean = false;
  proposedDockingPositionChanged: boolean = false;

  private destroy$ = new Subject<void>();

  quayService = inject(QuayService);
  ngZone: NgZone = inject(NgZone);
  noaDifferenceService = inject(NoaDifferenceService);

  readonly SELECTION_OPTIONS = {
    restrictToImage: true,
    showSelectionControl: false,
    showConfirmDenyButtons: false,
    styleConfirmDenyButtons: false,
    returnPixelCoordinates: false,
    keyboardShortcut: '',
    startRotated: false,
    startRotatedHeight: 0.1,
    prefixUrl: 'https://cdn.jsdelivr.net/gh/Benomrans/openseadragon-icons@main/images/',
    allowRotation: true,
  };

  ngOnInit() {
    this.checkIfProposedDockingPositionChanged();
    this.subscribeToCalendarDataChanges();
  }

  ngAfterViewInit() {
    this.initializeViewer();
  }

  private subscribeToCalendarDataChanges() {
    if (this.calendarData) {
      this.calendarData.valueChanges
        .pipe(takeUntil(this.destroy$))
        .subscribe(() => {
          if (this.selection) {
            this.updateSelectionFromFormData();
          }
        });
    }
  }

  private checkIfProposedDockingPositionChanged() {
    this.proposedDockingPositionChanged = this.noaDifferenceService.hasProposedDockingPositionChanged(
      this.noa,
      this.formattedDifferences,
      this.selectedEntry
    );
  }

  private initializeViewer() {
    this.ngZone.runOutsideAngular(() => {
        this.quayService.getVesselfinderMap().subscribe(
          blob => {
            if (this.destroy$.closed) return;
            const imageUrl = URL.createObjectURL(blob);
            const options = {
              element: this.container?.nativeElement,
              prefixUrl:
                  'https://cdn.jsdelivr.net/gh/Benomrans/openseadragon-icons@main/images/',
              visibilityRatio: 1,
              minPixelRatio: 1,
              showFullPageControl: false,
              constrainDuringPan: true,
              defaultZoomLevel: 	1,
              minZoomLevel: 	1,
              maxZoomLevel: 	6,
              tileSources: {
                url: imageUrl,
                type: 'image',
                buildPyramid: false,
                crossOriginPolicy: 'Anonymous',
                ajaxWithCredentials: false,
              },
            };

            if (this.container?.nativeElement) {
              this.viewer = OpenSeadragon({
                ...options
              });

              this.viewer.addHandler('open', () => {
                this.ngZone.run(() => {
                  this.initialized = true;
                });
                this.initializeSelectionPlugin();
              });
            } else {
              URL.revokeObjectURL(imageUrl);
            }
          }
      );
    });
  }

  private initializeSelectionPlugin() {
    let proposedDockingPosition = this.createOrLoadProposedDockingPosition();
    this.createSelection(proposedDockingPosition);
    this.selection.enable();
    this.addRotationIndicatorsToCorners();
    this.handlePanningInSelectionMode();
    this.patchSelectionToFormData();
    this.addLabelToSelection()
    this.mapInitialized.emit();
  }

  private addLabelToSelection(): void {
    const selectionBox = document.querySelector('.selection-box');
    if (selectionBox && this.noa?.ship?.name) {
      const label = document.createElement('span');
      label.classList.add('selection-label');
      label.textContent = this.noa.ship.name;

      selectionBox.appendChild(label);
    }
  }

  private createSelection(rect: any): void {
    this.selection = this.viewer.selection({
      ...this.SELECTION_OPTIONS,
      rect: rect,
      onSelectionChange: (rect: any) => {
        this.currentSelection = {
          x: rect.x,
          y: rect.y,
          width: rect.width,
          height: rect.height,
          rotation: rect.rotation || 0
        };
        this.patchSelectionToFormData();
        this.selectionChanged.emit(this.currentSelection);
      },
    });
  }

  private addRotationIndicatorsToCorners(): void {
    setTimeout(() => {
      const cornerElement = document.querySelector('.corner-1-handle');
      if (!cornerElement) return;

      const cornerEl = cornerElement as HTMLElement;
      if (cornerEl.querySelector('.rotation-arrow')) return;

      const arrow = document.createElement('div');
      arrow.className = 'rotation-arrow';
      arrow.innerHTML = '⟲';
      cornerEl.appendChild(arrow);
    }, 0);
  }

  private handlePanningInSelectionMode(): void {
    setTimeout(() => {
      this.viewer.addHandler('canvas-press', (event: any) => {
        const originalEvent = event.originalEvent;
        if (!originalEvent) return;

        const overlayWrapper = document.getElementById('overlay-wrapper');
        const isInsideSelection = this.isClickedInsideSelection(overlayWrapper, originalEvent, false);
        this.setPanningMode(!isInsideSelection);
      });
    }, 0);
  }

  private isClickedInsideSelection(overlayWrapper: HTMLElement | null, originalEvent: any, isInsideSelection: boolean): boolean {
    const clickX = originalEvent.clientX;
    const clickY = originalEvent.clientY;

    if (overlayWrapper) {
      const rect = overlayWrapper.getBoundingClientRect();
      const paddingX = rect.width * 0.30;
      const paddingY = rect.height * 0.30;
      isInsideSelection = this.isClickInsideBounds(clickX, clickY, rect, paddingX, paddingY);
    }

    if (!isInsideSelection) {
      const rotationArrow = document.querySelector('.rotation-arrow') as HTMLElement;
      if (rotationArrow) {
        const arrowRect = rotationArrow.getBoundingClientRect();
        isInsideSelection = this.isClickInsideBounds(clickX, clickY, arrowRect, 10, 10);
      }
    }

    return isInsideSelection;
  }

  private isClickInsideBounds(clickX: number, clickY: number, rect: DOMRect, paddingX: number, paddingY: number): boolean {
    return clickX >= rect.left - paddingX &&
           clickX <= rect.right + paddingX &&
           clickY >= rect.top - paddingY &&
           clickY <= rect.bottom + paddingY;
  }

  private setPanningMode(enabled: boolean): void {
    if (this.selection) {
      this.selection.isSelecting = !enabled;
      if (this.selection.innerTracker) {
        this.selection.innerTracker.setTracking(!enabled);
      }
      if (this.selection.element) {
        this.selection.element.style.pointerEvents = enabled ? 'none' : 'auto';
      }
    }
  }

  private createOrLoadProposedDockingPosition() {
    let existingRect;
    if (this.calendarData) {
      const x = this.calendarData.get('x')?.value;
      const y = this.calendarData.get('y')?.value;
      const width = this.calendarData.get('width')?.value;
      const height = this.calendarData.get('height')?.value;
      const rotation = this.calendarData.get('rotation')?.value;

      if (x !== null && y !== null && width !== null && height !== null) {
        existingRect = new OpenSeadragon.SelectionRect(x, y, width, height, rotation || 0);
        this.currentSelection = {
          x: x,
          y: y,
          width: width,
          height: height,
          rotation: rotation || 0
        };
      } else {
        const defaultX = 0.4;
        const defaultY = 0.2;
        const defaultWidth = 0.015;
        const defaultHeight = 0.04;
        const defaultRotation = 0;

        existingRect = new OpenSeadragon.SelectionRect(
            defaultX,
            defaultY,
            defaultWidth,
            defaultHeight,
            defaultRotation
        );

        this.currentSelection = {
          x: defaultX,
          y: defaultY,
          width: defaultWidth,
          height: defaultHeight,
          rotation: defaultRotation
        };
      }
    }
    return existingRect;
  }

  /**
   * Patch the current selection into the calendarData FormGroup
   * Adds fields: x, y, width, height, rotation
   */
  private patchSelectionToFormData(): void {

    if (!this.calendarData || !this.currentSelection) {
      return;
    }
    this.calendarData.patchValue({
      x: this.currentSelection.x,
      y: this.currentSelection.y,
      width: this.currentSelection.width,
      height: this.currentSelection.height,
      rotation: this.currentSelection.rotation
    }, { emitEvent: false });
  }

  private updateSelectionFromFormData(): void {
    if (!this.selection || !this.calendarData) {
      return;
    }

    const x = this.calendarData.get('x')?.value;
    const y = this.calendarData.get('y')?.value;
    const width = this.calendarData.get('width')?.value;
    const height = this.calendarData.get('height')?.value;
    const rotation = this.calendarData.get('rotation')?.value;

    if (this.selection) {
      this.selection.disable();
      this.selection = null;
    }

    this.currentSelection = {
      x: x,
      y: y,
      width: width,
      height: height,
      rotation: rotation || 0
    };

    const newRect = new OpenSeadragon.SelectionRect(x, y, width, height, rotation || 0);

    this.createSelection(newRect);
    this.selection.enable();
    this.addRotationIndicatorsToCorners();
    this.handlePanningInSelectionMode();
  }

  private centerOnSelection(): void {
    if (!this.viewer || !this.currentSelection) {
      return;
    }

    const rect = this.currentSelection;
    const centerX = rect.x + rect.width / 2;
    const centerY = rect.y + rect.height / 2;

    const viewport = this.viewer.viewport;
    const centerPoint = new OpenSeadragon.Point(centerX, centerY);

    viewport.zoomTo(1, centerPoint, true);
    viewport.panTo(centerPoint, true);
  }

  /**
   * Capture the current view with selection overlay and return as Blob
   * Uses html2canvas to capture the entire viewer container including DOM overlays
   * @returns Promise<Blob> - The captured image as a blob
   */
  async captureImage(): Promise<Blob | null> {
    if (!this.viewer) {
      return null;
    }

    this.centerOnSelection();

    try {
      const viewerElement = this.viewer.element;
      const containerElement = viewerElement.querySelector('.openseadragon-container') || viewerElement;

      if (!containerElement) {
        return null;
      }

      // Use html2canvas to capture the entire container including DOM overlays
      const canvas = await html2canvas(containerElement as HTMLElement, {
        useCORS: true,
        allowTaint: true,
        backgroundColor: null,
        logging: false,
        scale: 2,
        ignoreElements: (element): boolean => {
          // Ignore button controls but keep selection elements
          const title = element.getAttribute('title');
          return element.tagName === 'IMG' ||
                 element.classList.contains('openseadragon-button') ||
                 (title !== null && (title.includes('Zoom') || title.includes('home')));
        }
      });
      return new Promise((resolve, reject) => {
        canvas.toBlob((blob: Blob | null) => {
          if (blob) {
            resolve(blob);
          } else {
            reject(new Error('Failed to create blob from canvas'));
          }
        }, 'image/png');
      });
    } catch (error) {
      return null;
    }
  }


  ngOnDestroy() {
    this.destroy$.next();
    this.destroy$.complete();

    try {
      if (this.selection) {
        this.selection = null;
      }

      if (this.viewer) {
        this.viewer.destroy();
        this.viewer = null;
      }
    } catch (error) {
      console.error('Error during component cleanup:', error);
    }
  }
}
