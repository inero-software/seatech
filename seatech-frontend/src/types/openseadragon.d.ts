declare module 'openseadragon' {
  interface Viewer {
    selection(options: SelectionOptions): Selection;
  }

  interface SelectionOptions {
    viewer?: any;
    onSelection?: (rect: SelectionRect) => void;
    restrictToImage?: boolean;
    onSelectionChange?: (rect: SelectionRect | null) => void;
    showSelectionControl?: boolean;
    showConfirmDenyButtons?: boolean;
    styleConfirmDenyButtons?: boolean;
    returnPixelCoordinates?: boolean;
    keyboardShortcut?: string;
    rect?: SelectionRect | null;
    startRotated?: boolean;
    startRotatedHeight?: number;
    prefixUrl?: string;
    navImages?: {
      selection?: NavImageSet;
      selectionConfirm?: NavImageSet;
      selectionCancel?: NavImageSet;
    };
  }

  interface NavImageSet {
    REST?: string;
    GROUP?: string;
    HOVER?: string;
    DOWN?: string;
  }

  interface SelectionRect {
    x: number;
    y: number;
    width: number;
    height: number;
    rotation?: number;
  }

  class Selection {
    enable(): void;
    disable(): void;
    toggleState(): void;
    isActive(): boolean;
    getSelection(): SelectionRect | null;
    setSelection(rect: SelectionRect): void;
    clearSelection(): void;
  }

  class SelectionRect {
    constructor(x: number, y: number, width: number, height: number, rotation?: number);
    x: number;
    y: number;
    width: number;
    height: number;
    rotation: number;
  }
}
