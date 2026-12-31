/**
 * Centralized Icon Adapter — Powered by `lucide-react`
 *
 * RULE: All UI icons across the frontend MUST use `lucide-react` (either imported
 * from `lucide-react` directly or through this centralized CinemaIcons module).
 * Do NOT hand-craft inline <svg> icons or use emojis as UI action icons.
 * Only official brand logos (e.g., MoviePTITLogoIcon) may use custom SVG geometry.
 */
import {
  AlertCircle,
  AlertTriangle,
  Armchair,
  ArrowLeft,
  ArrowRight,
  Award,
  Banknote,
  BarChart3,
  Bell,
  Boxes,
  Building2,
  Calculator,
  Calendar,
  Camera,
  Check,
  CheckCircle2,
  ChevronDown,
  ChevronLeft,
  ChevronRight,
  Clock,
  Copy,
  CreditCard,
  Download,
  ExternalLink,
  Eye,
  EyeOff,
  Film,
  Flame,
  Gift,
  Globe,
  Image as ImageIcon,
  KeyRound,
  LayoutDashboard,
  List,
  Lock,
  LogOut,
  Mail,
  MapPin,
  Menu,
  MessageSquare,
  Pencil,
  Phone,
  Play,
  Plus,
  Popcorn,
  Printer,
  QrCode,
  RefreshCw,
  RotateCcw,
  ScanLine,
  Search,
  Send,
  Settings,
  ShieldCheck,
  SlidersHorizontal,
  Sparkles,
  Star,
  Ticket,
  Timer,
  Trash2,
  Unlock,
  Upload,
  User,
  Users,
  X,
  XCircle,
} from 'lucide-react';

export const MoviePTITLogoIcon = (props) => (
  <svg viewBox="0 0 1254 1254" fill="none" aria-hidden="true" {...props}>
    <path
      fill="var(--logo-mark)"
      fillRule="evenodd"
      d="M187 397 C187 326 237 286 299 286 C429 286 541 461 627 461 C713 461 825 286 955 286 C1017 286 1067 326 1067 397 V882 C1067 930 1026 969 979 969 H922 V489 C823 491 708 622 627 622 C546 622 431 491 332 489 V969 H275 C227 969 187 930 187 882 Z M251 343 C268 340 287 340 301 341 Q314 342 314 356 V395 Q314 407 301 407 L249 410 Q235 411 235 397 V360 Q235 346 251 343 Z M385 363 L425 385 Q439 393 439 406 V440 Q439 456 425 449 L384 426 Q372 420 372 407 V375 Q372 358 385 363 Z M495 435 L527 460 Q540 470 540 481 V513 Q540 532 527 523 L495 500 Q482 492 482 479 V445 Q482 427 495 435 Z M603 501 Q628 505 653 501 Q667 498 667 512 V552 Q667 566 653 567 Q627 570 603 567 Q589 566 589 552 V514 Q589 498 603 501 Z M759 435 L727 460 Q714 470 714 481 V513 Q714 532 727 523 L759 500 Q772 492 772 479 V445 Q772 427 759 435 Z M869 363 L829 385 Q815 393 815 406 V440 Q815 456 829 449 L870 426 Q882 420 882 407 V375 Q882 358 869 363 Z M1003 343 C986 340 967 340 953 341 Q940 342 940 356 V395 Q940 407 953 407 L1005 410 Q1019 411 1019 397 V360 Q1019 346 1003 343 Z"
    />
    <path
      fill="var(--ink-inverse)"
      d="M478 665 C478 633 502 616 531 634 L754 763 C780 778 780 801 754 817 L531 953 C502 970 478 953 478 922 Z"
    />
  </svg>
);

const withLucideDefaults = (LucideComponent) => {
  const Wrapped = ({ size = 20, strokeWidth = 2, ...props }) => (
    <LucideComponent size={size} strokeWidth={strokeWidth} aria-hidden="true" {...props} />
  );
  Wrapped.displayName = `Cinema${LucideComponent.displayName || LucideComponent.name || 'Icon'}`;
  return Wrapped;
};

// Existing CinemaIcons exports (backward-compatible across all pages)
export const FilmIcon = withLucideDefaults(Film);
export const SearchIcon = withLucideDefaults(Search);
export const ClockIcon = withLucideDefaults(Clock);
export const GlobeIcon = withLucideDefaults(Globe);
export const CalendarIcon = withLucideDefaults(Calendar);
export const SparkIcon = withLucideDefaults(Sparkles);
export const FlameIcon = withLucideDefaults(Flame);
export const MessageIcon = withLucideDefaults(MessageSquare);
export const SendIcon = withLucideDefaults(Send);
export const TicketIcon = withLucideDefaults(Ticket);
export const UserIcon = withLucideDefaults(User);
export const UsersIcon = withLucideDefaults(Users);
export const KeyIcon = withLucideDefaults(KeyRound);
export const MapPinIcon = withLucideDefaults(MapPin);
export const PhoneIcon = withLucideDefaults(Phone);
export const MailIcon = withLucideDefaults(Mail);
export const ChevronDownIcon = withLucideDefaults(ChevronDown);
export const ChevronLeftIcon = withLucideDefaults(ChevronLeft);
export const ChevronRightIcon = withLucideDefaults(ChevronRight);
export const CheckCircleIcon = withLucideDefaults(CheckCircle2);
export const XCircleIcon = withLucideDefaults(XCircle);
export const TimerIcon = withLucideDefaults(Timer);
export const DownloadIcon = withLucideDefaults(Download);
export const EyeIcon = withLucideDefaults(Eye);
export const EyeOffIcon = withLucideDefaults(EyeOff);
export const LogoutIcon = withLucideDefaults(LogOut);

// Additional standard icons for Admin, Staff POS, Gate Check-in, and CRUD tables
export const DashboardIcon = withLucideDefaults(LayoutDashboard);
export const BuildingIcon = withLucideDefaults(Building2);
export const ScanIcon = withLucideDefaults(ScanLine);
export const QrCodeIcon = withLucideDefaults(QrCode);
export const PopcornIcon = withLucideDefaults(Popcorn);
export const GiftIcon = withLucideDefaults(Gift);
export const ReportIcon = withLucideDefaults(BarChart3);
export const ShieldIcon = withLucideDefaults(ShieldCheck);
export const BellIcon = withLucideDefaults(Bell);
export const SettingsIcon = withLucideDefaults(Settings);
export const BoxIcon = withLucideDefaults(Boxes);
export const MenuIcon = withLucideDefaults(Menu);
export const ExternalLinkIcon = withLucideDefaults(ExternalLink);
export const ListIcon = withLucideDefaults(List);
export const PlusIcon = withLucideDefaults(Plus);
export const EditIcon = withLucideDefaults(Pencil);
export const TrashIcon = withLucideDefaults(Trash2);
export const LockIcon = withLucideDefaults(Lock);
export const UnlockIcon = withLucideDefaults(Unlock);
export const PrinterIcon = withLucideDefaults(Printer);
export const BanknoteIcon = withLucideDefaults(Banknote);
export const CreditCardIcon = withLucideDefaults(CreditCard);
export const CalculatorIcon = withLucideDefaults(Calculator);
export const CameraIcon = withLucideDefaults(Camera);
export const UploadIcon = withLucideDefaults(Upload);
export const ImageFileIcon = withLucideDefaults(ImageIcon);
export const RefreshIcon = withLucideDefaults(RefreshCw);
export const RotateCcwIcon = withLucideDefaults(RotateCcw);
export const ArmchairIcon = withLucideDefaults(Armchair);
export const AlertTriangleIcon = withLucideDefaults(AlertTriangle);
export const AlertCircleIcon = withLucideDefaults(AlertCircle);
export const CheckIcon = withLucideDefaults(Check);
export const XIcon = withLucideDefaults(X);
export const ArrowLeftIcon = withLucideDefaults(ArrowLeft);
export const ArrowRightIcon = withLucideDefaults(ArrowRight);
export const StarIcon = withLucideDefaults(Star);
export const PlayIcon = withLucideDefaults(Play);
export const CopyIcon = withLucideDefaults(Copy);
export const AwardIcon = withLucideDefaults(Award);
export const SlidersIcon = withLucideDefaults(SlidersHorizontal);
