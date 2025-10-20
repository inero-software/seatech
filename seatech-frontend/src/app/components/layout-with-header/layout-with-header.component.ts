import { Component } from '@angular/core';
import { NavbarComponent } from "../navbar/navbar.component";
import { SidebarComponent } from "../sidebar/sidebar.component";

@Component({
  selector: 'app-layout-with-header',
  standalone: true,
  imports: [NavbarComponent, SidebarComponent],
  templateUrl: './layout-with-header.component.html',
  styleUrl: './layout-with-header.component.scss'
})
export class LayoutWithHeaderComponent {
}
