import {
  Component,
  ElementRef,
  EventEmitter,
  inject,
  Input,
  NgZone,
  OnDestroy,
  OnInit,
  Output,
  ViewChild,
} from '@angular/core';
import { ProgressSpinnerModule } from 'primeng/progressspinner';
import { Quay } from '../../../models/quay.model';
import OpenSeadragon from 'openseadragon';
import {
  createOSDAnnotator,
  OpenSeadragonAnnotator,
  UserSelectAction,
} from '@annotorious/openseadragon';
import { StaticResourceService } from '../../../services/static-resource.service';
import { finalize, Subject, takeUntil } from 'rxjs';

@Component({
  selector: 'app-map',
  standalone: true,
  imports: [ProgressSpinnerModule],
  templateUrl: './map.component.html',
  styleUrl: './map.component.scss',
})
export class MapComponent implements OnInit, OnDestroy {
  @Input() quays: Quay[] = [];
  @Output() mapInitialized = new EventEmitter<void>();
  @Input() fittingQuays: Quay[] = [];

  @ViewChild('container') container!: ElementRef;
  viewer: any;
  annotations: any = [];
  annotator: OpenSeadragonAnnotator | undefined;
  annotatorAvailable: OpenSeadragonAnnotator | undefined;
  initialized: boolean = false;
  
  private destroy$ = new Subject<void>();
  private initTimeoutId: any;
  private annotationsTimeoutId: any;

  staticResourceService = inject(StaticResourceService);
  ngZone: NgZone = inject(NgZone);

  ngOnInit() {
    this.initializeViewer();
  }

  private initializeViewer() {
    this.ngZone.runOutsideAngular(() => {
      this.initialized = false;
      this.initTimeoutId = setTimeout(() => {
        this.staticResourceService.fetchMapImage()
          .pipe(
            takeUntil(this.destroy$),
            finalize(() => {
              if (this.viewer) {
                this.viewer.addHandler('open', () => {
                  this.initAnnotations();
                });
              }
            })
          ).subscribe(
            blob => {
              if (this.destroy$.closed) return;
              
              const imageUrl = URL.createObjectURL(blob);
              const commonOptions = {
                element: this.container?.nativeElement,
                prefixUrl:
                  'https://cdn.jsdelivr.net/gh/Benomrans/openseadragon-icons@main/images/',
                visibilityRatio: 1,
                minPixelRatio: 1,
                showFullPageControl: false,
                maxZoomLevel: 7,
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
                  ...commonOptions,
                  constrainDuringPan: true,
                });
                this.disableKeyboardControls();
                this.initialized = true;
              } else {
                URL.revokeObjectURL(imageUrl);
              }
            }
          );
      });
    });
  }

  private disableKeyboardControls() {
    this.viewer.addHandler(
      'canvas-key',
      function (event: { preventDefaultAction: boolean }) {
        event.preventDefaultAction = true;
      }
    );
  }

  private initAnnotations() {
    if (this.destroy$.closed) return;
    
    this.annotationsTimeoutId = setTimeout(() => {
      if (!this.viewer || this.destroy$.closed) return;
      
      this.annotator = createOSDAnnotator(this.viewer, {
        drawingEnabled: false,
        style: {
          fill: '#444444',
          fillOpacity: 0.25,
        },
      });
      
      if (this.annotator) {
        this.annotator.setUserSelectAction(UserSelectAction.NONE);
        this.staticResourceService.fetchMapAnnotations()
          .pipe(takeUntil(this.destroy$))
          .subscribe({
            next: (annotations: any) => {
              if (!this.annotator || this.destroy$.closed) return;
              
              this.annotator.setAnnotations(annotations);
              this.onAnnotationsInitialized(annotations);
              this.annotator.setUserSelectAction(UserSelectAction.NONE);
            }
          });
      }
    }, 100);
  }

  private onAnnotationsInitialized(annotations: any) {
    this.annotations = annotations;
    this.updateQuayAnnotations();
    this.mapInitialized.emit();
  }

  private updateQuayAnnotations() {
    /***
      * Update the color of fitting quays
     */
    const quayAnnotations = this.getAvailableQuayAnnotations();
    this.annotatorAvailable = createOSDAnnotator(this.viewer, {
      drawingEnabled: false,
      style: {
        fill: '#0055FF',
        fillOpacity: 0.25,
      },
    });

    const annotations = this.annotator!.getAnnotations();

    quayAnnotations.forEach((annotation: any) => {
      if (annotations.includes(annotation)) {
        this.annotator!.removeAnnotation(annotation);
      }
      this.annotatorAvailable!.addAnnotation(annotation);
    });

    this.annotatorAvailable.setUserSelectAction(UserSelectAction.NONE);
  }

  selectQuay(quay: Quay) {
    const annotation = this.getQuayAnnotation(quay);
    if (annotation) {
      this.panToAnnotation(annotation);
    }
  }

  getAvailableQuayAnnotations() {
    return this.fittingQuays.map((quay) => this.getQuayAnnotation(quay)).flat();
  }

  getQuayAnnotation(quay: Quay) {
    return this.annotations?.find((ann: any) => ann.bodies[0].value == quay.name);
  }

  panToAnnotation(annotation: any) {
    const { bounds } = annotation.target.selector.geometry;
    const x = (bounds.maxX + bounds.minX) / 2;
    const y = (bounds.maxY + bounds.minY) / 2;
    const { x: dimX, y: dimY } = this.viewer.world
      .getItemAt(0)
      .getContentSize();
    const maxY = dimY / dimX;
    const normalizedX = x / dimX;
    const normalizedY = (y / dimY) * maxY;
    this.viewer.viewport.panTo(
      new OpenSeadragon.Point(normalizedX, normalizedY)
    );
    this.viewer.viewport.zoomTo(5);
  }

  ngOnDestroy() {
    // Cancel any pending timeouts
    if (this.initTimeoutId) {
      clearTimeout(this.initTimeoutId);
    }
    
    if (this.annotationsTimeoutId) {
      clearTimeout(this.annotationsTimeoutId);
    }
    
    this.destroy$.next();
    this.destroy$.complete();
    
    try {
      if (this.annotatorAvailable) {
        this.annotatorAvailable.destroy();
        this.annotatorAvailable = undefined;
      }
      
      if (this.annotator) {
        this.annotator.destroy();
        this.annotator = undefined;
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
